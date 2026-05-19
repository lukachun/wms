package com.wms.inbound.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("inbound_order")
public class InboundOrderPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private String bizType;
    private Long warehouseId;
    private Long ownerId;
    private Long supplierId;
    private LocalDate expectedArrivalDate;
    private String status;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
