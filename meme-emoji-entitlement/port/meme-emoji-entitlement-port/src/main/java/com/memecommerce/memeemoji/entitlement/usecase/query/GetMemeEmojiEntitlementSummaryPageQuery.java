package com.memecommerce.memeemoji.entitlement.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeEmojiEntitlementSummaryPageQuery {
  private final PageRequest pageRequest;
  private final String userSub;

  @Builder
  private GetMemeEmojiEntitlementSummaryPageQuery(PageRequest pageRequest, String userSub) {
    this.pageRequest = pageRequest;
    this.userSub = requireNonBlank("userSub", userSub);
  }

  public static GetMemeEmojiEntitlementSummaryPageQuery of(PageRequest pageRequest, String userSub){
    return GetMemeEmojiEntitlementSummaryPageQuery.builder()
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
