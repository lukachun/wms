package com.wms.modules.master.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("owner")
public class Owner {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ownerCode;

    private String ownerName;

    private String contact;

    private String phone;

    private String address;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
