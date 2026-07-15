package com.memecommerce.commerce.metric.infra.export.service;

import com.memecommerce.commerce.metric.infra.export.repository.CommerceMetricOutboundDdbAdapterV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceMetricCommandOutboundPortImplV1 implements CommerceMetricCommandOutboundPortV1 {
  private final Clock clock;
  private final CommerceMetricOutboundDdbAdapterV1 adapter;

  @Override
  public long incrementViewCount(String targetType, String targetId) {
    return adapter.incrementViewCount(targetType, targetId, Instant.now(clock));
  }
}
