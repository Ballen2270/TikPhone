package com.tikphone.sales.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sales_order")
public class SalesOrder extends BaseEntity {

    private String orderNo;
    private Long customerId;
    private Long orgId;
    private Long phoneStockId;
    private String imei;
    private String modelName;
    private BigDecimal totalAmount;
    private Integer paymentType; // 1=Full, 2=Installment
    private Long installmentId;
    private Long salesUserId;
    private Integer status; // 1=Pending, 2=Deposit paid, 3=Installment pending, 4=Closed, 5=Cancelled
    private BigDecimal paidAmount;
    private LocalDateTime orderTime;
    private String remark;

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String customerName;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String salesUserName;
}
