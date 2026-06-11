package com.tikphone.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Phone stock status
 */
@Getter
@AllArgsConstructor
public enum PhoneStockStatus {

    IN_STOCK(1, "在库"),
    RESERVED(2, "已预留"),
    SOLD(3, "已售出"),
    REPAIR(4, "维修中");

    private final int code;
    private final String name;
}
