package com.wms.modules.master.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sku")
public class Sku {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String skuCode;

    private String skuName;

    private String category;

    private String spec;

    private String unit;

    private BigDecimal weight;

    private BigDecimal volume;

    private Integer shelfLifeDays;

    private String batchRule;

    private String serialRule;

    private String barcode;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
