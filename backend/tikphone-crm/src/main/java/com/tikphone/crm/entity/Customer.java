package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("customer")
public class Customer extends BaseEntity {

    private String customerNo;
    private String customerName;
    private String phone;
    private String region;
    private String avatarColor;

    // Source tracking
    private String sourcePlatform;
    private String sourceAccount;
    private String sourceVideo;

    // Assignment
    private Long assignedUserId;
    private LocalDateTime assignedTime;
    private Long orgId;

    // Status & Level
    private Integer customerStatus;
    private String customerLevel;

    // Timestamps
    private LocalDateTime firstContactTime;
    private LocalDateTime lastContactTime;
    private Long lastFollowUpId;

    // Auto follow-up tracking
    private LocalDateTime nextFollowUpTime;
    private Integer reminderLevel;
    private LocalDateTime lastReminderTime;

    // Customer pool
    private Integer isInPool;
    private LocalDateTime poolEnterTime;
    private Integer reclaimCount;

    private String remark;

    // Transient fields (not in DB)
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String assignedUserName;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private CustomerNeed need;
}
