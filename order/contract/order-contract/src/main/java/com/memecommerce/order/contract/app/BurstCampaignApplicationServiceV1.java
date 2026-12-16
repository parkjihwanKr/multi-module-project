package com.memecommerce.order.contract.app;

public interface BurstCampaignApplicationServiceV1 {
  void assertAccepting(String productId);
  void monitor();
}
