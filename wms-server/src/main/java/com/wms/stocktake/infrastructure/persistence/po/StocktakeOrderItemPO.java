package com.wms.stocktake.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("stocktake_order_item")
public class StocktakeOrderItemPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long locationId;
    private Long skuId;
    private String batchNo;
    private BigDecimal systemQty;
    private BigDecimal actualQty;
    private BigDecimal diffQty;
    private String diffReason;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
