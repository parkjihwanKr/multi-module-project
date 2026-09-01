package com.memecommerce.emoji.item.entitlement.contract.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiItemEntitlementSummaryPageRequest {
  private final PageRequest pageRequest;
  private final String userSub;
  private final String type;
  private final Boolean isDerivative;

  @Builder
  private GetEmojiItemEntitlementSummaryPageRequest(
      PageRequest pageRequest,
      String userSub,
      String type,
      Boolean isDerivative) {
    this.pageRequest = pageRequest;
    this.userSub = userSub;
    this.type = type == null || type.isBlank() ? "EMOJI_ITEM" : type;
    this.isDerivative = isDerivative;
  }

  public static GetEmojiItemEntitlementSummaryPageRequest of(
      PageRequest pageRequest,
      String userSub,
      String type,
      Boolean isDerivative) {
    if (pageRequest == null) 
      throw new IllegalArgumentException("pageRequest는 필수입니다.");
    if (userSub == null || userSub.isBlank()) 
      throw new IllegalArgumentException("userSub는 필수입니다.");

    return GetEmojiItemEntitlementSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .userSub(userSub.trim())
        .type(type)
        .isDerivative(isDerivative)
        .build();
  }
}
