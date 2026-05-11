package com.memecommerce.promotion.app.policy.register;

import java.time.Instant;

public interface PromotionRegistrationPolicy {
  void validate(
      String requesterSub,
      String promotionProductId,
      String productSnapshotId,
      String productOwnerSub,
      Instant productOnSalesStartAt,
      Instant productOnSalesEndAt,
      Instant startAt,
      Instant endAt);
}
