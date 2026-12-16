package com.memecommerce.order.port.burst.prepare;

public interface BurstCampaignControlServiceV1 {
  boolean isClosed();
  boolean isCapacityReduced();
  void close(String reason);
  void reduceCapacity();
}
