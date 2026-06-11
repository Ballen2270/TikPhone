package com.tikphone.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Customer level
 */
@Getter
@AllArgsConstructor
public enum CustomerLevel {

    S("S", "今天可能成交"),
    A("A", "7天内成交"),
    B("B", "1个月内成交"),
    C("C", "长期跟进"),
    D("D", "低意向客户"),
    X("X", "黑名单");

    private final String code;
    private final String description;
}
