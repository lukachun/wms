package com.wms.modules.inventory.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inventory_lock")
public class InventoryLock {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long inventoryId;
    private String bizType;
    private String bizNo;
    private BigDecimal lockedQty;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
