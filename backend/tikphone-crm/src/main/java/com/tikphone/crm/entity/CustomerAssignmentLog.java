package com.tikphone.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("customer_assignment_log")
public class CustomerAssignmentLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long customerId;
    private Long fromUserId;
    private Long toUserId;
    private String reason;  // ASSIGN/RECLAIM/RESIGN/TRANSFER
    private LocalDateTime assignedAt;
}
