package com.wms.outbound.domain.repository;

import com.wms.outbound.domain.model.PickTask;
import java.util.List;

public record PickTaskPage(List<PickTask> records, long total) {}
