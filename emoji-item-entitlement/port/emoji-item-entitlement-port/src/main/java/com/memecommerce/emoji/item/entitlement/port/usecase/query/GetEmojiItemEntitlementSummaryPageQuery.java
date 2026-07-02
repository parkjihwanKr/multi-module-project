package com.memecommerce.emoji.item.entitlement.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemEntitlementSummaryPageQuery {
  private final PageRequest pageRequest;
  private final String userSub;
  private final EmojiItemEntitlementFilter filter;

  @Builder
  private GetEmojiItemEntitlementSummaryPageQuery(
      PageRequest pageRequest,
      String userSub,
      EmojiItemEntitlementFilter filter) {
    this.pageRequest = pageRequest;
    this.userSub = userSub == null ? null : userSub.trim();
    this.filter = filter == null ? EmojiItemEntitlementFilter.ALL : filter;
  }

  public static GetEmojiItemEntitlementSummaryPageQuery of(
      PageRequest pageRequest,
      String userSub,
      EmojiItemEntitlementFilter filter) {
    if (pageRequest == null) {
      throw new IllegalArgumentException("pageRequest는 필수입니다.");
    }
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub는 필수입니다.");
    }

    return GetEmojiItemEntitlementSummaryPageQuery.builder()
        .pageRequest(pageRequest)
        .userSub(userSub)
        .filter(filter)
        .build();
  }
}
