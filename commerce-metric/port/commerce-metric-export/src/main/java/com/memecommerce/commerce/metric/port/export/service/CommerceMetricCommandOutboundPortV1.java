package com.memecommerce.commerce.metric.port.export.service;

public interface CommerceMetricCommandOutboundPortV1 {
  void incrementViewCount(String targetType, String targetId);
}
