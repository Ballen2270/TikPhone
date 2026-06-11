package com.tikphone.sales.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("employee_daily_stat")
public class EmployeeDailyStat {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long orgId;
    private LocalDate statDate;
    private Integer newCustomers;
    private Integer repliedCustomers;
    private Integer followedCustomers;
    private Integer visitedCustomers;
    private Integer closedCustomers;
    private BigDecimal salesAmount;
}
