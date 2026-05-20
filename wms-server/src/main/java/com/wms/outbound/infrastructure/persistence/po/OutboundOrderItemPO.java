package com.wms.outbound.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("outbound_order_item")
public class OutboundOrderItemPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long skuId;
    private BigDecimal requiredQty;
    private BigDecimal allocatedQty;
    private BigDecimal pickedQty;
    private String batchNo;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
