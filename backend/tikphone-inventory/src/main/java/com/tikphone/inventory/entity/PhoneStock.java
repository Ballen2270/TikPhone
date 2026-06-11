package com.tikphone.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("phone_stock")
public class PhoneStock extends BaseEntity {

    private String imei;
    private String brand;
    private String model;
    private String color;
    private String storage;
    private Integer batteryHealth;
    private BigDecimal purchaseCost;
    private BigDecimal salePrice;
    private Long orgId;
    private Integer status; // 1=In stock, 2=Reserved, 3=Sold, 4=In repair
    private Long reservedOrderId;
    private Long soldOrderId;
    private LocalDate stockInDate;
}
