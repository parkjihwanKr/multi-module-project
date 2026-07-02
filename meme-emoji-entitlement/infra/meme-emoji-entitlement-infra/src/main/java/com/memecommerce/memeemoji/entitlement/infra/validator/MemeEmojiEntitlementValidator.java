package com.memecommerce.memeemoji.entitlement.infra.validator;

import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementCustomException;
import com.memecommerce.memeemoji.entitlement.domain.exception.MemeEmojiEntitlementExceptionCode;
import com.memecommerce.memeemoji.entitlement.usecase.query.GetMemeEmojiEntitlementSummaryPageQuery;

public class MemeEmojiEntitlementValidator {
  public void validateGetMySummaryPage(GetMemeEmojiEntitlementSummaryPageQuery query) {
    requireNonNull("query", query);
    requireNonBlank("userSub", query.getUserSub());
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
