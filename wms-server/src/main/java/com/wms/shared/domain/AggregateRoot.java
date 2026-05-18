package com.wms.shared.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public abstract class AggregateRoot extends BaseEntity {
}
