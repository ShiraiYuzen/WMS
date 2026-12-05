package com.example.wms.service.support;

import com.example.wms.common.Dict;
import com.example.wms.common.StatusCodes;
import com.example.wms.common.SqlSupport;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class VoAssembler {

    private final SqlSupport sql;

    public VoAssembler(SqlSupport sql) {
        this.sql = sql;
    }

    public Map<String, Object> orderVo(String orderNo) {
        Map<String, Object> o = sql.one("SELECT * FROM `order` WHERE order_no=?", orderNo);
        if (o == null) return null;
        enrichOrder(o);
        o.put("items", sql.list("SELECT * FROM order_item WHERE order_no=? ORDER BY line_no", orderNo));
        return o;
    }

    public void enrichOrder(Map<String, Object> o) {
        String st = BizNumbers.str(o.get("status"));
        o.put("statusDesc", Dict.desc("orderStatus", st));
        o.put("priorityDesc", Dict.desc("priority", BizNumbers.str(o.get("priority"))));
        o.put("poolable", StatusCodes.Order.CREATED.equals(st) || StatusCodes.Order.POOLED.equals(st));
    }

    public Map<String, Object> waveVo(String waveNo) {
        Map<String, Object> w = sql.one("SELECT * FROM wave WHERE wave_no=?", waveNo);
        if (w == null) return null;
        enrichWave(w);
        List<Map<String, Object>> orders = sql.list(
                "SELECT o.* FROM `order` o JOIN wave_order wo ON wo.order_no=o.order_no " +
                        "WHERE wo.wave_no=? ORDER BY wo.seq_no", waveNo);
        for (Map<String, Object> o : orders) enrichOrder(o);
        w.put("orders", orders);
        return w;
    }

    public void enrichWave(Map<String, Object> w) {
        String st = BizNumbers.str(w.get("status"));
        w.put("statusDesc", Dict.desc("waveStatus", st));
        w.put("strategyDesc", Dict.desc("waveStrategy", BizNumbers.str(w.get("strategy"))));
        w.put("progress", waveProgress(st));
        w.put("currentNode", waveNode(st));
    }

    private int waveProgress(String st) {
        if (st == null) return 0;
        return switch (st) {
            case StatusCodes.Wave.CREATED -> 5;
            case StatusCodes.Wave.ASSIGNED -> 20;
            case StatusCodes.Wave.PICKING -> 45;
            case StatusCodes.Wave.PICKED -> 65;
            case StatusCodes.Wave.REVIEWING -> 78;
            case StatusCodes.Wave.REVIEWED -> 90;
            case StatusCodes.Wave.HANDOVERED -> 100;
            case StatusCodes.Wave.CLOSED -> 100;
            default -> 0;
        };
    }

    private String waveNode(String st) {
        if (st == null) return "待分配";
        return switch (st) {
            case StatusCodes.Wave.CREATED -> "待分配拣货员";
            case StatusCodes.Wave.ASSIGNED -> "待开始拣货";
            case StatusCodes.Wave.PICKING -> "拣货执行中";
            case StatusCodes.Wave.PICKED -> "拣货完成，待复核";
            case StatusCodes.Wave.REVIEWING -> "复核打包中";
            case StatusCodes.Wave.REVIEWED -> "复核完成，待交接";
            case StatusCodes.Wave.HANDOVERED -> "已出库交接";
            case StatusCodes.Wave.CLOSED -> "已归档";
            case StatusCodes.Wave.CANCELLED -> "已取消";
            default -> st;
        };
    }

    public Map<String, Object> pickTaskVo(String taskNo) {
        Map<String, Object> t = sql.one("SELECT * FROM pick_task WHERE task_no=?", taskNo);
        if (t == null) return null;
        enrichTask(t);
        t.put("items", sql.list("SELECT * FROM pick_item WHERE task_no=? ORDER BY seq_no", taskNo));
        return t;
    }

    public void enrichTask(Map<String, Object> t) {
        t.put("statusDesc", Dict.desc("pickTaskStatus", BizNumbers.str(t.get("status"))));
        int itemCount = BizNumbers.i(t.get("itemCount"));
        int finished = BizNumbers.i(t.get("finishedCount"));
        t.put("progress", itemCount == 0 ? 0 : Math.min(100, Math.round(finished * 100f / itemCount)));
    }

    public Map<String, Object> reviewVo(String reviewNo) {
        Map<String, Object> r = sql.one("SELECT * FROM review WHERE review_no=?", reviewNo);
        if (r == null) return null;
        enrichReview(r);
        fillReviewItems(r);
        return r;
    }

    /**
     * 回填复核明细：shouldItems（含按行封顶的 pickedQty）+ diffItems。
     * 详情与列表共用，避免两套代码对同一字段给出不同值。
     */
    public void fillReviewItems(Map<String, Object> review) {
        if (review == null) return;
        String orderNo = BizNumbers.str(review.get("orderNo"));
        String waveNo = BizNumbers.str(review.get("waveNo"));
        String reviewNo = BizNumbers.str(review.get("reviewNo"));
        List<Map<String, Object>> shouldItems = sql.list(
                "SELECT * FROM order_item WHERE order_no=? ORDER BY line_no", orderNo);
        Map<String, Integer> pickedBySku = new HashMap<>();
        if (waveNo != null && orderNo != null) {
            for (Map<String, Object> row : sql.list(
                    "SELECT sku_code, COALESCE(SUM(actual_qty),0) picked FROM pick_item "
                            + "WHERE wave_no=? AND FIND_IN_SET(?, related_order_nos) > 0 "
                            + "GROUP BY sku_code",
                    waveNo, orderNo)) {
                pickedBySku.put(BizNumbers.str(row.get("skuCode")), BizNumbers.i(row.get("picked")));
            }
        }
        for (Map<String, Object> item : shouldItems) {
            String sku = BizNumbers.str(item.get("skuCode"));
            int picked = pickedBySku.getOrDefault(sku, 0);
            // 同一 SKU 在多订单波次里按波次合并拣货，聚合值会大于本单需求量，需按行封顶
            item.put("pickedQty", Math.min(picked, BizNumbers.i(item.get("qty"))));
        }
        review.put("shouldItems", shouldItems);
        review.put("diffItems", sql.list("SELECT * FROM review_diff WHERE review_no=? ORDER BY id", reviewNo));
    }

    public void enrichReview(Map<String, Object> r) {
        r.put("statusDesc", Dict.desc("reviewStatus", BizNumbers.str(r.get("status"))));
        r.put("diffTypeDesc", Dict.desc("diffType", BizNumbers.str(r.get("diffType"))));
    }

    public Map<String, Object> shortageVo(long id) {
        Map<String, Object> s = sql.one("SELECT * FROM shortage WHERE id=?", id);
        if (s == null) return null;
        enrichShortage(s);
        return s;
    }

    public void enrichShortage(Map<String, Object> s) {
        s.put("statusDesc", Dict.desc("shortageStatus", BizNumbers.str(s.get("status"))));
        s.put("reasonDesc", Dict.desc("shortageReason", BizNumbers.str(s.get("reason"))));
        s.put("handleTypeDesc", Dict.desc("shortageHandleType", BizNumbers.str(s.get("handleType"))));
    }

    public Map<String, Object> handoverVo(String handoverNo) {
        Map<String, Object> h = sql.one("SELECT * FROM handover WHERE handover_no=?", handoverNo);
        if (h == null) return null;
        h.put("statusDesc", Dict.desc("handoverStatus", BizNumbers.str(h.get("status"))));
        return h;
    }

    public String employeeName(String employeeNo) {
        if (employeeNo == null) return null;
        Map<String, Object> e = sql.one("SELECT employee_name FROM employee WHERE employee_no=?", employeeNo);
        return e == null ? null : BizNumbers.str(e.get("employeeName"));
    }

    public String carrierName(String carrierCode) {
        if (carrierCode == null) return null;
        Map<String, Object> c = sql.one("SELECT carrier_name FROM carrier WHERE carrier_code=?", carrierCode);
        return c == null ? null : BizNumbers.str(c.get("carrierName"));
    }
}
