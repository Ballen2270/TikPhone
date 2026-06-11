package com.tikphone.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_in_record")
public class StockInRecord extends BaseEntity {

    private String stockInNo;
    private Long phoneStockId;
    private String imei;
    private String brand;
    private String model;
    private String color;
    private String storage;
    private Integer batteryHealth;
    private BigDecimal purchaseCost;
    private String supplier;
    private Long orgId;
    private Long operatorId;
    private String remark;
}
