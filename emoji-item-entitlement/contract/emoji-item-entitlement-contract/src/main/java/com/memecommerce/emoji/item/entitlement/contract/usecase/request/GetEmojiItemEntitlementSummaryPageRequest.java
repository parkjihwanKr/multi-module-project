package com.memecommerce.emoji.item.entitlement.contract.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemEntitlementSummaryPageRequest {
  private final PageRequest pageRequest;
  private final String userSub;
  private final String filter;

  @Builder
  private GetEmojiItemEntitlementSummaryPageRequest(
      PageRequest pageRequest,
      String userSub,
      String filter) {
    this.pageRequest = pageRequest;
    this.userSub = userSub;
    this.filter = filter == null ? "ALL" : filter;
  }

  public static GetEmojiItemEntitlementSummaryPageRequest of(
      PageRequest pageRequest,
      String userSub,
      String filter) {
    if (pageRequest == null) 
      throw new IllegalArgumentException("pageRequest는 필수입니다.");
    if (userSub == null || userSub.isBlank()) 
      throw new IllegalArgumentException("userSub는 필수입니다.");

    return GetEmojiItemEntitlementSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .userSub(userSub.trim())
        .filter(filter)
        .build();
  }
}
