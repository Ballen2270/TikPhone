package com.tikphone.sales.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("installment_contract")
public class InstallmentContract extends BaseEntity {

    private String contractNo;
    private Long orderId;
    private Long customerId;
    private Long orgId;
    private String modelName;
    private String platform;
    private BigDecimal totalAmount;
    private BigDecimal downPayment;
    private BigDecimal remainingAmount;
    private Integer terms;
    private BigDecimal monthlyPayment;
    private BigDecimal paidAmount;
    private Integer remainingPayments;
    private LocalDateTime nextPaymentDate;
    private Integer status; // 1=Reviewing, 2=Active, 3=Settled, 4=Overdue, 5=Defaulted

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String customerName;
}
