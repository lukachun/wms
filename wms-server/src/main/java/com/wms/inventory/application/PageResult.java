package com.wms.inventory.application;

import java.util.List;

public record PageResult<T>(List<T> records, long total) {}
