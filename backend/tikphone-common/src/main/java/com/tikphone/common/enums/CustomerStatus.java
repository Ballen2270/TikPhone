package com.tikphone.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Customer status - Sales funnel stages
 */
@Getter
@AllArgsConstructor
public enum CustomerStatus {

    NEW(1, "新客户"),
    CONTACTED(2, "已联系"),
    NEED_CONFIRMED(3, "需求确认"),
    QUOTED(4, "已报价"),
    INSTALLMENT_REVIEW(5, "分期审核中"),
    APPOINTMENT(6, "预约到店"),
    VISITED(7, "已到店"),
    CLOSED(8, "已成交"),
    NOT_CLOSED(9, "未成交"),
    LOST(10, "失联");

    private final int code;
    private final String name;

    public static CustomerStatus fromCode(int code) {
        for (CustomerStatus status : values()) {
            if (status.code == code) return status;
        }
        throw new IllegalArgumentException("Invalid CustomerStatus code: " + code);
    }
}
