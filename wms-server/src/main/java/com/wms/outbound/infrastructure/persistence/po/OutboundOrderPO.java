package com.wms.outbound.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("outbound_order")
public class OutboundOrderPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private String bizType;
    private Long warehouseId;
    private Long ownerId;
    private Long customerId;
    private String status;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
