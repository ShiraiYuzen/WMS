package com.example.wms.service.support;

import com.example.wms.common.SqlSupport;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Component
public class BizNumbers {

    private final SqlSupport sql;

    public BizNumbers(SqlSupport sql) {
        this.sql = sql;
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
    }

    public static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    public static int i(Object o) {
        if (o == null) return 0;
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (Exception e) {
            return 0;
        }
    }

    public static double d(Object o) {
        if (o == null) return 0d;
        if (o instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (Exception e) {
            return 0d;
        }
    }


    /** 非空且非纯空白 */
    public static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** Map/JSON 里的整型 id；非法或缺失时返回 0 */
    public static long longVal(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(o));
        } catch (Exception e) {
            return 0L;
        }
    }

    /** 正整数，否则回退默认值（波次容量等配置用） */
    public static int intOr(Object o, int def) {
        if (o == null) return def;
        if (o instanceof Number n) {
            int v = n.intValue();
            return v > 0 ? v : def;
        }
        try {
            int v = Integer.parseInt(String.valueOf(o));
            return v > 0 ? v : def;
        } catch (Exception e) {
            return def;
        }
    }

    /** 解析时长秒数；任一端缺失或格式错误时返回 0 */
    public static int secondsBetween(String start, String end) {
        if (start == null || start.isBlank() || end == null || end.isBlank()) return 0;
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return (int) Math.max(0, (f.parse(end).getTime() - f.parse(start).getTime()) / 1000);
        } catch (Exception e) {
            return 0;
        }
    }

    @SuppressWarnings("unchecked")
    public static List<String> strList(Object o) {
        if (o instanceof List<?> list) {
            List<String> r = new ArrayList<>();
            for (Object x : list) if (x != null) r.add(String.valueOf(x));
            return r;
        }
        return Collections.emptyList();
    }

    private String nextNo(String prefix, String table, String column) {
        String p = prefix + today().replace("-", "");
        long c = sql.count("SELECT COUNT(*) FROM " + table + " WHERE " + column + " LIKE ?", p + "%");
        return p + String.format("%03d", c + 1);
    }

    public String nextWaveNo() {
        return nextNo("WV", "wave", "wave_no");
    }

    public String nextReviewNo() {
        return nextNo("RV", "review", "review_no");
    }

    public String nextShortageNo() {
        return nextNo("SH", "shortage", "shortage_no");
    }

    public String nextHandoverNo() {
        return nextNo("HO", "handover", "handover_no");
    }
}
