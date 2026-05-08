package com.wms.modules.master.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("warehouse_zone")
public class WarehouseZone {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;

    private String zoneCode;

    private String zoneName;

    private String zoneType;

    private String temperatureLayer;

    private Integer status;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
