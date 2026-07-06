package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.validator;

import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlementStatus;
import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementCustomException;
import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementExceptionCode;

public class MemeEmojiEntitlementConsumerEventValidator {
  public void save(MemeEmojiEntitlement entitlement){
    requireNonNull("entitlement", entitlement);
    requireNonBlank("id", entitlement.getId());
    requireNonBlank("userSub", entitlement.getUserSub());
    requireNonBlank("memeEmojiPackId", entitlement.getMemeEmojiPackId());
    requireNonBlank("orderId", entitlement.getOrderId());
    requireNonBlank("paymentId", entitlement.getPaymentId());
    requireNonBlank("purchaseIdempotencyKey", entitlement.getPurchaseIdempotencyKey());
    requireNonNull("status", entitlement.getStatus());
    requireNonNull("purchasedAt", entitlement.getPurchasedAt());
    requireNonNull("createdAt", entitlement.getCreatedAt());
    requireNonNull("updatedAt", entitlement.getUpdatedAt());
    requireNonNull("ver", entitlement.getVer());

    if (entitlement.getStatus() != MemeEmojiEntitlementStatus.OWNED) {
      throw invalid("status");
    }
  }
  private static void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw invalid(fieldName);
    }
  }

  private static void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw invalid(fieldName);
    }
  }

  private static MemeEmojiEntitlementCustomException invalid(String fieldName) {
    return new MemeEmojiEntitlementCustomException(
        MemeEmojiEntitlementExceptionCode.INVALID_ARGUMENT, fieldName);
  }
}
