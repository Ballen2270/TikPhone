package com.tikphone.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    private String menuName;
    private String menuCode;
    private Integer menuType;  // 1=Directory, 2=Menu, 3=Button
    private Long parentId;
    private String path;
    private String icon;
    private String permission;
    private Integer sortOrder;
    private Integer status;
}
