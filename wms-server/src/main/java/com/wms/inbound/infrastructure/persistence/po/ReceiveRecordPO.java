package com.wms.inbound.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("receive_record")
public class ReceiveRecordPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long orderItemId;
    private Long skuId;
    private BigDecimal qty;
    private String batchNo;
    private String serialNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private Long operatorId;
    private LocalDateTime receiveTime;
    private LocalDateTime createdAt;
}
