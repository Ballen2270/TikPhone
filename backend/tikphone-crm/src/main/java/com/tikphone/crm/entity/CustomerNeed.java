package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("customer_need")
public class CustomerNeed {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long customerId;
    private String intendedModel;
    private String intendedBrand;
    private String color;
    private String storage;
    private BigDecimal budgetMin;
    private BigDecimal budgetMax;
    private Integer paymentType;  // 1=Full, 2=Installment
    private BigDecimal downPayment;
    private Integer installmentTerms;
    private Integer hasTradeIn;
    private String tradeInModel;
    private BigDecimal tradeInValue;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
