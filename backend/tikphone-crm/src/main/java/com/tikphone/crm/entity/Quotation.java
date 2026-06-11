package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("quotation")
public class Quotation extends BaseEntity {

    private String quotationNo;
    private Long customerId;
    private Long phoneStockId;
    private String modelName;
    private BigDecimal quotedPrice;
    private Integer paymentType;
    private LocalDateTime validUntil;
    private Integer status;  // 1=Valid, 2=Expired, 3=Converted, 4=Rejected
    private Long executorId;
    private Long orgId;

    // Transient
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String customerName;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String executorName;
}
