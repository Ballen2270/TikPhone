package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("follow_up_record")
public class FollowUpRecord extends BaseEntity {

    private Long customerId;
    private Integer followUpType;  // 1=Phone, 2=WhatsApp, 3=Store, 4=Home
    private String content;
    private String customerFeedback;
    private Long executorId;
    private LocalDateTime followUpTime;
    private LocalDateTime nextFollowUpTime;

    // Transient
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String executorName;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String customerName;
}
