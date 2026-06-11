package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("appointment")
public class Appointment extends BaseEntity {

    private String appointmentNo;
    private Long customerId;
    private LocalDateTime appointmentTime;
    private Long orgId;
    private Integer appointmentType;  // 1=Experience, 2=View phone, 3=Installment
    private Long receiverId;
    private Integer status;  // 1=Pending, 2=Confirmed, 3=Visited, 4=No-show, 5=Cancelled
    private String remark;

    // Transient
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String customerName;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String receiverName;
}
