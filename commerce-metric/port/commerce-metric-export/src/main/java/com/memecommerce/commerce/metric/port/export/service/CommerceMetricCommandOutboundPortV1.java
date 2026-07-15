package com.memecommerce.commerce.metric.port.export.service;

public interface CommerceMetricCommandOutboundPortV1 {
  long incrementViewCount(String targetType, String targetId);
}
