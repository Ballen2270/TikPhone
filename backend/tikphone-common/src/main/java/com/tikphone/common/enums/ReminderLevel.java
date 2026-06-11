package com.tikphone.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Follow-up reminder levels
 */
@Getter
@AllArgsConstructor
public enum ReminderLevel {

    NONE(0, "无"),
    H24(1, "24小时"),
    H72(2, "72小时"),
    D7(3, "7天"),
    D15(4, "15天");

    private final int level;
    private final String name;

    public static ReminderLevel fromLevel(int level) {
        for (ReminderLevel r : values()) {
            if (r.level == level) return r;
        }
        return NONE;
    }
}
