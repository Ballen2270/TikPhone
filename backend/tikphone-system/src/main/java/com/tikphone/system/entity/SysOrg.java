package com.tikphone.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_org")
public class SysOrg extends BaseEntity {

    private String orgName;
    private Integer orgType;   // 1=HQ, 2=Store
    private Long parentId;
    private String address;
    private String phone;
    private Integer status;
    private Integer sortOrder;
}
