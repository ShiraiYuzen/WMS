package com.example.wms.service;

import com.example.wms.common.AuthContext;
import com.example.wms.common.LoginUser;
import com.example.wms.common.SqlSupport;
import org.springframework.stereotype.Service;
import com.example.wms.common.StatusCodes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final SqlSupport sql;
    private final Stats stats;

    public DashboardService(SqlSupport sql, Stats stats) {
        this.sql = sql;
        this.stats = stats;
    }

    public Map<String, Object> summary(int days) {
        LoginUser me = AuthContext.require();
        boolean admin = me.hasRole(StatusCodes.Role.ADMIN);

        String end = LocalDate.now().toString();
        String start = startOf(days);
        Map<String, Object> overview = stats.overview(start, end);

        List<Map<String, Object>> pipeline = new ArrayList<>();
        pipeline.add(stage("订单汇聚",
                count("SELECT COUNT(*) FROM `order` WHERE status=?", StatusCodes.Order.CREATED),
                count("SELECT COUNT(*) FROM `order` WHERE status=?", StatusCodes.Order.POOLED)));
        pipeline.add(stage("波次生成",
                count("SELECT COUNT(*) FROM wave WHERE status=?", StatusCodes.Wave.CREATED),
                count("SELECT COUNT(*) FROM wave WHERE status=?", StatusCodes.Wave.ASSIGNED)));
        pipeline.add(stage("拣货执行",
                count("SELECT COUNT(*) FROM pick_task WHERE status=?", StatusCodes.PickTask.WAITING),
                count("SELECT COUNT(*) FROM pick_task WHERE status=?", StatusCodes.PickTask.PICKING)));
        pipeline.add(stage("复核打包",
                count("SELECT COUNT(*) FROM review WHERE status=?", StatusCodes.Review.WAITING),
                count("SELECT COUNT(*) FROM review WHERE status=?", StatusCodes.Review.DIFF)));
        pipeline.add(stage("出库交接",
                count("SELECT COUNT(*) FROM wave WHERE status=?", StatusCodes.Wave.REVIEWED),
                count("SELECT COUNT(*) FROM wave WHERE status=?", StatusCodes.Wave.HANDOVERED)));

        List<Map<String, Object>> todos = new ArrayList<>();
        if (admin || me.hasRole("WAVE_OPERATOR")) {
            todos.add(todo("待汇聚订单", count("SELECT COUNT(*) FROM `order` WHERE status=?", StatusCodes.Order.CREATED), "/order", StatusCodes.Role.WAVE_OPERATOR));
            todos.add(todo("待生成波次订单", count("SELECT COUNT(*) FROM `order` WHERE status=?", StatusCodes.Order.POOLED), "/wave", StatusCodes.Role.WAVE_OPERATOR));
            todos.add(todo("待处理缺货", count("SELECT COUNT(*) FROM shortage WHERE status=?", StatusCodes.Shortage.PENDING), "/shortage", StatusCodes.Role.WAVE_OPERATOR));
        }
        if (admin || me.hasRole("PICKER")) {
            long n = admin
                    ? count("SELECT COUNT(*) FROM pick_task WHERE status IN (?,?)", StatusCodes.PickTask.WAITING, StatusCodes.PickTask.PICKING)
                    : count("SELECT COUNT(*) FROM pick_task WHERE status IN (?,?) AND picker_no=?",
                            StatusCodes.PickTask.WAITING, StatusCodes.PickTask.PICKING, me.employeeNo());
            todos.add(todo("待拣货任务", n, "/pick", StatusCodes.Role.PICKER));
        }
        if (admin || me.hasRole("REVIEWER")) {
            long n = admin
                    ? count("SELECT COUNT(*) FROM review WHERE status=?", StatusCodes.Review.WAITING)
                    : count("SELECT COUNT(*) FROM review WHERE status=? AND reviewer_no=?", StatusCodes.Review.WAITING, me.employeeNo());
            todos.add(todo("待复核订单", n, "/review", StatusCodes.Role.REVIEWER));
            todos.add(todo("待交接波次", count("SELECT COUNT(*) FROM wave WHERE status=?", StatusCodes.Wave.REVIEWED), "/handover", StatusCodes.Role.REVIEWER));
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("overview", overview);
        r.put("pipeline", pipeline);
        r.put("todos", todos);
        return r;
    }

    public List<Map<String, Object>> trend(int days) {
        return stats.trend(startOf(days), LocalDate.now().toString());
    }

    private static String startOf(int days) {
        int span = Math.min(Math.max(days, 1), 90);
        return LocalDate.now().minusDays(span - 1L).toString();
    }

    private long count(String s) {
        return sql.count(s);
    }

    private long count(String s, Object... args) {
        return sql.count(s, args);
    }

    private static Map<String, Object> stage(String stage, long pending, long working) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("stage", stage);
        m.put("pending", pending);
        m.put("working", working);
        return m;
    }

    private static Map<String, Object> todo(String name, long count, String path, String role) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("count", count);
        m.put("path", path);
        m.put("role", role);
        return m;
    }
}
