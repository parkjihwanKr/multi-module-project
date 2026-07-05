package com.memecommerce.commerce.metric.port.export.service;

public interface CommerceMetricQueryOutboundPortV1 {
  long getViewCount(String targetType, String targetId);
}
