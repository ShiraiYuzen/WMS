package com.example.wms.common;

/**
 * 业务状态码常量（与库表 status 字段、Dict 分组 code 对齐）。
 * 展示文案仍走 {@link Dict}；这里只放写入/判断用的稳定 code，避免魔法字符串散落。
 */
public final class StatusCodes {

    private StatusCodes() {
    }

    public static final class Order {
        private Order() {
        }

        public static final String CREATED = "CREATED";
        public static final String POOLED = "POOLED";
        public static final String WAVED = "WAVED";
        public static final String PICKED = "PICKED";
        public static final String REVIEWED = "REVIEWED";
        public static final String OUTBOUND = "OUTBOUND";
        public static final String CANCELLED = "CANCELLED";
    }

    public static final class Wave {
        private Wave() {
        }

        public static final String CREATED = "CREATED";
        public static final String ASSIGNED = "ASSIGNED";
        public static final String PICKING = "PICKING";
        public static final String PICKED = "PICKED";
        public static final String REVIEWING = "REVIEWING";
        public static final String REVIEWED = "REVIEWED";
        /** 历史拼写，已入库；勿随意改值 */
        public static final String HANDOVERED = "HANDOVERED";
        public static final String CLOSED = "CLOSED";
        public static final String CANCELLED = "CANCELLED";
    }

    public static final class PickTask {
        private PickTask() {
        }

        public static final String WAITING = "WAITING";
        public static final String PICKING = "PICKING";
        public static final String FINISHED = "FINISHED";
        public static final String EXCEPTION = "EXCEPTION";
        public static final String CANCELLED = "CANCELLED";
    }

    public static final class PickItem {
        private PickItem() {
        }

        public static final String PENDING = "PENDING";
        public static final String PICKED = "PICKED";
        public static final String SHORTAGE = "SHORTAGE";
        public static final String PARTIAL = "PARTIAL";
    }

    public static final class Review {
        private Review() {
        }

        public static final String WAITING = "WAITING";
        public static final String PASS = "PASS";
        public static final String DIFF = "DIFF";
    }

    public static final class Shortage {
        private Shortage() {
        }

        public static final String PENDING = "PENDING";
        public static final String HANDLED = "HANDLED";
        public static final String CLOSED = "CLOSED";
    }

    public static final class Handover {
        private Handover() {
        }

        public static final String CREATED = "CREATED";
        public static final String CONFIRMED = "CONFIRMED";
        public static final String REJECTED = "REJECTED";
        public static final String CANCELLED = "CANCELLED";
    }

    public static final class Role {
        private Role() {
        }

        public static final String ADMIN = "ADMIN";
        public static final String WAVE_OPERATOR = "WAVE_OPERATOR";
        public static final String PICKER = "PICKER";
        public static final String REVIEWER = "REVIEWER";
    }
}
