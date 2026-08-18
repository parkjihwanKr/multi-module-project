package com.memecommerce.emoji.item.entitlement.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemEntitlementSummaryPageQuery {
  private final PageRequest pageRequest;
  private final String userSub;
  private final EmojiItemEntitlementFilter type;

  @Builder
  private GetEmojiItemEntitlementSummaryPageQuery(
      PageRequest pageRequest,
      String userSub,
      EmojiItemEntitlementFilter type) {
    this.pageRequest = pageRequest;
    this.userSub = userSub == null ? null : userSub.trim();
    this.type = type == null ? EmojiItemEntitlementFilter.EMOJI_ITEM : type;
  }

  public static GetEmojiItemEntitlementSummaryPageQuery of(
      PageRequest pageRequest,
      String userSub,
      EmojiItemEntitlementFilter type) {
    if (pageRequest == null) {
      throw new IllegalArgumentException("pageRequest는 필수입니다.");
    }
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub는 필수입니다.");
    }

    return GetEmojiItemEntitlementSummaryPageQuery.builder()
        .pageRequest(pageRequest)
        .userSub(userSub)
        .type(type)
        .build();
  }
}
