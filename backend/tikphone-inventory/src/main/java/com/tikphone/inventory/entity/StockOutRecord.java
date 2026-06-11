package com.tikphone.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_out_record")
public class StockOutRecord extends BaseEntity {

    private String stockOutNo;
    private Long phoneStockId;
    private String imei;
    private String brand;
    private String model;
    private Integer outType; // 1=Sale, 2=Transfer, 3=Repair, 4=Return
    private Long orderId;
    private Long targetOrgId;
    private Long orgId;
    private Long operatorId;
    private String remark;
}
