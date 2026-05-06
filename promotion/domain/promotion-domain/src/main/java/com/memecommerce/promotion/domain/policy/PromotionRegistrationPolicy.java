package com.memecommerce.promotion.domain.policy;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.time.Instant;

public final class PromotionRegistrationPolicy {
  private PromotionRegistrationPolicy() {}

  public static void validate(
      String requesterSub,
      String promotionProductId,
      String productSnapshotId,
      String productOwnerSub,
      Instant startAt,
      Instant endAt
  ) {
    if (requesterSub == null
        || promotionProductId == null
        || productSnapshotId == null
        || productOwnerSub == null
        || startAt == null
        || endAt == null) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST);
    }

    if (!promotionProductId.equals(productSnapshotId)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "Promotion request productId does not match product snapshot id.");
    }

    if (!requesterSub.equals(productOwnerSub)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.PRODUCT_OWNER_MISMATCH);
    }

    if (!startAt.isBefore(endAt)) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_REGISTRATION_REQUEST,
          "Promotion startAt must be before endAt.");
    }
  }
}
