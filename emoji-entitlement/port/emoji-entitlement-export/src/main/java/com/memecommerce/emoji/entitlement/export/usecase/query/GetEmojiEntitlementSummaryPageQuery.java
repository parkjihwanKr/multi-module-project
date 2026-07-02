package com.memecommerce.emoji.entitlement.export.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiEntitlementSummaryPageQuery {
  private final PageRequest pageRequest;
  private final String userSub;

  @Builder
  private GetEmojiEntitlementSummaryPageQuery(PageRequest pageRequest, String userSub) {
    this.pageRequest = pageRequest;
    this.userSub = requireNonBlank("userSub", userSub);
  }

  public static GetEmojiEntitlementSummaryPageQuery of(PageRequest pageRequest, String userSub) {
    return GetEmojiEntitlementSummaryPageQuery.builder()
        .pageRequest(pageRequest)
        .userSub(userSub)
        .build();
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
