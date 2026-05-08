package com.wms.modules.master.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("warehouse_location")
public class WarehouseLocation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;

    private Long zoneId;

    private String locationCode;

    private String locationType;

    private BigDecimal capacityQty;

    private BigDecimal capacityVolume;

    private BigDecimal capacityWeight;

    private Integer isMixSkuAllowed;

    private Integer isMixBatchAllowed;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
