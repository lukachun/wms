package com.wms.inventory.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("inventory_transaction")
public class InventoryTransactionPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private String bizNo;
    private Long warehouseId;
    private Long ownerId;
    private Long skuId;
    private Long locationId;
    private String batchNo;
    private String serialNo;
    private BigDecimal changeQty;
    private BigDecimal beforeQty;
    private BigDecimal afterQty;
    private Long operatorId;
    private LocalDateTime operateTime;
    private String remark;
    private LocalDateTime createdAt;
}
