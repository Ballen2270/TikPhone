package com.tikphone.sales.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("installment_payment")
public class InstallmentPayment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long contractId;
    private Integer periodNumber;
    private BigDecimal amount;
    private LocalDateTime paymentDate;
    private String paymentMethod;
    private Integer status; // 1=Pending, 2=Paid, 3=Overdue, 4=Waived
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
