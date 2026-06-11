package com.tikphone.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Payment type
 */
@Getter
@AllArgsConstructor
public enum PaymentType {

    FULL(1, "全款"),
    INSTALLMENT(2, "分期");

    private final int code;
    private final String name;
}
