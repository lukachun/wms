package com.wms.modules.inventory.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("inventory")
public class Inventory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private String serialNo;
    private String stockStatus;
    private BigDecimal qtyOnHand;
    private BigDecimal qtyAvailable;
    private BigDecimal qtyLocked;
    private BigDecimal qtyInTransit;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    @Version
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
