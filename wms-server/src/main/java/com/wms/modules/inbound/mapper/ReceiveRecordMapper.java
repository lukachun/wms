package com.wms.modules.inbound.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wms.modules.inbound.model.entity.ReceiveRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReceiveRecordMapper extends BaseMapper<ReceiveRecord> {
}
