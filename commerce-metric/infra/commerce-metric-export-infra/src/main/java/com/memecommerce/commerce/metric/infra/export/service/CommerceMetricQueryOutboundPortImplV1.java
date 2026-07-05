package com.memecommerce.commerce.metric.infra.export.service;

import com.memecommerce.commerce.metric.infra.export.repository.CommerceMetricOutboundDdbAdapterV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceMetricQueryOutboundPortImplV1 implements CommerceMetricQueryOutboundPortV1 {
  private final CommerceMetricOutboundDdbAdapterV1 adapter;

  @Override
  public long getViewCount(String targetType, String targetId) {
    return adapter.getViewCount(targetType, targetId);
  }
}
