package com.example.wms.service;

import com.example.wms.common.AuthContext;
import com.example.wms.common.Dict;
import com.example.wms.common.SqlSupport;
import com.example.wms.common.LoginUser;
import com.example.wms.dto.PageResult;
import com.example.wms.service.support.BizNumbers;
import com.example.wms.service.support.OperationLogService;
import com.example.wms.service.support.VoAssembler;
import com.example.wms.common.RetryOnDuplicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import com.example.wms.common.StatusCodes;
import com.example.wms.dto.ReviewDiffItemRequest;
import com.example.wms.dto.ReviewSubmitRequest;

import java.util.*;

@Service
public class ReviewService {

    private final SqlSupport sql;
    private final BizNumbers bizNumbers;
    private final VoAssembler voAssembler;
    private final OperationLogService operationLogService;
    private final TransactionTemplate transactionTemplate;

    public ReviewService(SqlSupport sql, BizNumbers bizNumbers, VoAssembler voAssembler,
                         OperationLogService operationLogService,
                         PlatformTransactionManager transactionManager) {
        this.sql = sql;
        this.bizNumbers = bizNumbers;
        this.voAssembler = voAssembler;
        this.operationLogService = operationLogService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }
    /** 待复核波次：这是复核岗的工作队列，只对复核员与主管开放 */
    public List<Map<String, Object>> pendingWaves() {
        List<Map<String, Object>> waves = sql.list("SELECT * FROM wave WHERE status IN (?,?) ORDER BY pick_finish_time ASC, id ASC", StatusCodes.Wave.PICKED, StatusCodes.Wave.REVIEWING);
        for (Map<String, Object> w : waves) voAssembler.enrichWave(w);
        return waves;
    }

    /** 领取复核：复核人恒为当前登录人，不再接受 reviewerNo 参数（SEC-18） */
    public List<Map<String, Object>> claim(String waveNo) {
        return RetryOnDuplicate.run(transactionTemplate, "复核单号冲突，请稍后重试",
                () -> claimOnce(waveNo));
    }

    private List<Map<String, Object>> claimOnce(String waveNo) {
        LoginUser me = AuthContext.require();
        Map<String, Object> w = sql.one( "SELECT * FROM wave WHERE wave_no=?", waveNo);
        if (w == null) throw new IllegalArgumentException("波次不存在：" + waveNo);
        String st = BizNumbers.str(w.get("status"));
        if (!StatusCodes.Wave.PICKED.equals(st) && !StatusCodes.Wave.REVIEWING.equals(st)) {
            throw new IllegalStateException("波次当前状态（" + Dict.desc("waveStatus", st) + "）不可复核");
        }
        String reviewerNo = me.employeeNo();
        String name = me.employeeName() != null ? me.employeeName() : voAssembler.employeeName(reviewerNo);

        List<Map<String, Object>> orders = sql.list(
                "SELECT o.* FROM `order` o JOIN wave_order wo ON wo.order_no=o.order_no " +
                        "WHERE wo.wave_no=? ORDER BY wo.seq_no", waveNo);
        String now = BizNumbers.now();
        for (Map<String, Object> o : orders) {
            String orderNo = BizNumbers.str(o.get("orderNo"));
            Map<String, Object> exist = sql.one(
                    "SELECT * FROM review WHERE wave_no=? AND order_no=?", waveNo, orderNo);
            if (exist == null) {
                sql.update("INSERT INTO review (review_no,wave_no,order_no,reviewer_no,reviewer_name,status,should_sku_count,should_qty,actual_qty,diff_type,diff_qty,start_time,create_time) VALUES (?,?,?,?,?, ?, ?,?,?, 'NONE', 0, ?, ?)", bizNumbers.nextReviewNo(), waveNo, orderNo, reviewerNo, name, StatusCodes.Review.WAITING, BizNumbers.i(o.get("skuCount")), BizNumbers.i(o.get("totalQty")), BizNumbers.i(o.get("totalQty")), now, now);
            }
        }
        sql.update("UPDATE wave SET status=?, reviewer_no=?, reviewer_name=? WHERE wave_no=?", StatusCodes.Wave.REVIEWING, reviewerNo, name, waveNo);
        operationLogService.log("REVIEW", waveNo, "REVIEW_CLAIM", "领取复核", reviewerNo, name, me.role(),
                "复核订单数=" + orders.size());

        List<Map<String, Object>> reviews = sql.list(
                "SELECT review_no FROM review WHERE wave_no=? ORDER BY id", waveNo);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> r : reviews) {
            result.add(voAssembler.reviewVo(BizNumbers.str(r.get("reviewNo"))));
        }
        return result;
    }

    /**
     * 提交复核。
     *
     * <p>只允许 WAITING → PASS/DIFF，已出结果的单据拒绝再次提交，
     * 否则可以用后一次提交覆盖前一次结论（SEC-15）；
     * 复核人恒为当前登录人（SEC-18）。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(ReviewSubmitRequest body) {
        LoginUser me = AuthContext.require();
        if (body == null) throw new IllegalArgumentException("请求体不能为空");
        String reviewNo = body.getReviewNo();
        Map<String, Object> r = sql.one( "SELECT * FROM review WHERE review_no=?", reviewNo);
        if (r == null) throw new IllegalArgumentException("复核单不存在：" + reviewNo);

        String curStatus = BizNumbers.str(r.get("status"));
        if (!StatusCodes.Review.WAITING.equals(curStatus)) {
            throw new IllegalStateException("该复核单已是「" + Dict.desc("reviewStatus", curStatus)
                    + "」，不能重复提交；如需更正请走差异处理流程");
        }

        String reviewerNo = me.employeeNo();
        String reviewerName = me.employeeName() != null ? me.employeeName() : BizNumbers.str(r.get("reviewerName"));
        int shouldQty = BizNumbers.i(r.get("shouldQty"));
        int actualQty = body.getActualQty() == null ? shouldQty : body.getActualQty();
        if (actualQty < 0) throw new IllegalArgumentException("实盘数量不能为负数");

        List<ReviewDiffItemRequest> diffItems = body.getDiffItems() == null
                ? Collections.emptyList() : body.getDiffItems();

        // 服务端自算数量差：有差额却无明细 → 拒绝（挡住 actual=0 直接 PASS）
        // 多货/错货的额外 SKU 不参与原单行等式（方案 A）
        int qtyGap = actualQty - shouldQty;
        if (qtyGap != 0 && diffItems.isEmpty()) {
            throw new IllegalArgumentException(
                    "实盘与应盘差 " + qtyGap + " 件，请登记差异明细");
        }

        Set<String> orderSkus = new HashSet<>();
        for (Map<String, Object> oi : sql.list(
                "SELECT sku_code FROM order_item WHERE order_no=?", BizNumbers.str(r.get("orderNo")))) {
            String sku = BizNumbers.str(oi.get("skuCode"));
            if (sku != null) orderSkus.add(sku);
        }

        String now = BizNumbers.now();
        int duration = BizNumbers.secondsBetween(BizNumbers.str(r.get("startTime")), now);

        String status;
        String diffType;
        int diffQty = 0;
        String diffDetail = null;

        if (diffItems.isEmpty()) {
            status = StatusCodes.Review.PASS;
            diffType = "NONE";
        } else {
            status = StatusCodes.Review.DIFF;
            diffType = diffItems.get(0).getDiffType();
            int lineDiff = 0; // 仅原单 SKU：Σ(should - actual)，应等于 -qtyGap
            for (ReviewDiffItemRequest d : diffItems) {
                int shouldLine = BizNumbers.i(d.getShouldQty());
                int actualLine = BizNumbers.i(d.getActualQty());
                int dq = d.getDiffQty() != null ? d.getDiffQty() : shouldLine - actualLine;
                diffQty += dq;
                String sku = d.getSkuCode();
                if (sku != null && orderSkus.contains(sku)) {
                    lineDiff += shouldLine - actualLine;
                }
            }
            if (lineDiff != -qtyGap) {
                throw new IllegalArgumentException(
                        "原单行差异合计 " + lineDiff + " 件与实盘差 " + qtyGap + " 件不一致，请核对后重试");
            }
            diffDetail = "差异 " + diffItems.size() + " 项，合计 " + diffQty + " 件";
        }

        // 条件更新：状态必须是 WAITING，天然防止并发/重复提交
        int n = sql.update("UPDATE review SET reviewer_no=?, reviewer_name=?, status=?, actual_qty=?, diff_type=?, diff_qty=?, diff_detail=?, pack_material=?, package_count=?, weight=?, finish_time=?, duration_sec=?, remark=? WHERE review_no=? AND status=?", reviewerNo, reviewerName, status, actualQty, diffType, diffQty, diffDetail, body.getPackMaterial(), body.getPackageCount(), body.getWeight(), now, duration, body.getRemark(), reviewNo, StatusCodes.Review.WAITING);
        if (n == 0) {
            throw new IllegalStateException("该复核单已被其他人提交，请刷新后查看");
        }

        // 状态迁移成功后再落差异明细，避免"单据没提交成功却留下差异行"
        for (ReviewDiffItemRequest d : diffItems) {
            int dq = d.getDiffQty() != null ? d.getDiffQty()
                    : BizNumbers.i(d.getShouldQty()) - BizNumbers.i(d.getActualQty());
            sql.update("INSERT INTO review_diff (review_no,wave_no,order_no,sku_code,sku_name,diff_type," +
                            "should_qty,actual_qty,diff_qty,responsible_stage,responsible_no,remark,create_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    reviewNo, BizNumbers.str(r.get("waveNo")), BizNumbers.str(r.get("orderNo")),
                    d.getSkuCode(), d.getSkuName(), d.getDiffType(),
                    BizNumbers.i(d.getShouldQty()), BizNumbers.i(d.getActualQty()), dq,
                    d.getResponsibleStage(), d.getResponsibleNo(),
                    d.getRemark(), now);
        }

        String waveNo = BizNumbers.str(r.get("waveNo"));
        finishWaveIfDone(waveNo, now, me);

        operationLogService.log("REVIEW", reviewNo, "REVIEW_SUBMIT", "提交复核", reviewerNo, reviewerName, me.role(),
                "结果=" + Dict.desc("reviewStatus", status) + (diffQty != 0 ? "，差异=" + diffQty + " 件" : ""));
        return voAssembler.reviewVo(reviewNo);
    }

    public PageResult<Map<String, Object>> page(
            String reviewNo,
            String waveNo,
            String orderNo,
            String status,
            String diffType,
            String reviewerNo,
            int pageNum,
            int pageSize) {

        LoginUser me = AuthContext.require();
        // 复核员只看自己名下的复核单；主管/波次员可按工号筛选或看全量
        String scope = me.hasRole(StatusCodes.Role.ADMIN, StatusCodes.Role.WAVE_OPERATOR)
                ? (BizNumbers.notBlank(reviewerNo) ? reviewerNo.trim() : null)
                : me.employeeNo();

        StringBuilder q = new StringBuilder("SELECT * FROM review WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (BizNumbers.notBlank(reviewNo)) { q.append(" AND review_no LIKE ?"); args.add("%" + reviewNo.trim() + "%"); }
        if (BizNumbers.notBlank(waveNo)) { q.append(" AND wave_no=?"); args.add(waveNo); }
        if (BizNumbers.notBlank(orderNo)) { q.append(" AND order_no=?"); args.add(orderNo); }
        if (BizNumbers.notBlank(status)) { q.append(" AND status=?"); args.add(status); }
        if (BizNumbers.notBlank(diffType)) { q.append(" AND diff_type=?"); args.add(diffType); }
        if (scope != null) { q.append(" AND reviewer_no=?"); args.add(scope); }
        q.append(" ORDER BY create_time DESC, id DESC");

        Map<String, Object> pg = this.sql.page(q.toString(), pageNum, pageSize, args.toArray());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) pg.get("records");
        for (Map<String, Object> r : rows) {
            voAssembler.enrichReview(r);
            voAssembler.fillReviewItems(r);
        }
        return new PageResult<>(rows, ((Number) pg.get("total")).longValue(), pageNum, pageSize);
    }

    public Map<String, Object> detail(String reviewNo) {
        Map<String, Object> r = voAssembler.reviewVo(reviewNo);
        if (r == null) throw new IllegalArgumentException("复核单不存在：" + reviewNo);
        return r;
    }

    // ---------------- 内部 ----------------

    private void finishWaveIfDone(String waveNo, String now, LoginUser me) {
        if (waveNo == null) return;
        long waiting = sql.count("SELECT COUNT(*) FROM review WHERE wave_no=? AND status=?", waveNo, StatusCodes.Review.WAITING);
        if (waiting == 0) {
            sql.update("UPDATE wave SET status=?, review_finish_time=? WHERE wave_no=?", StatusCodes.Wave.REVIEWED, now, waveNo);
            sql.update("UPDATE `order` SET status=? WHERE wave_no=? AND status=?", StatusCodes.Order.REVIEWED, waveNo, StatusCodes.Order.PICKED);
            operationLogService.log("REVIEW", waveNo, "REVIEW_FINISH", "复核完成", me.employeeNo(), me.employeeName(), me.role(),
                    "波次复核完成");
        }
    }


}


