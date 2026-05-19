package com.wms.inbound.domain.repository;

import com.wms.inbound.domain.model.PutawayTask;
import java.util.List;

public record PutawayTaskPage(List<PutawayTask> records, long total) {}
