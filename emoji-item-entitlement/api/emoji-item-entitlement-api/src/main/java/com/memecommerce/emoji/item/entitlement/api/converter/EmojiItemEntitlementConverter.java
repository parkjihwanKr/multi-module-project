package com.memecommerce.emoji.item.entitlement.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.emoji.item.entitlement.contract.usecase.request.GetEmojiItemEntitlementSummaryPageRequest;

public class EmojiItemEntitlementConverter {
  private EmojiItemEntitlementConverter(){}

  public static GetEmojiItemEntitlementSummaryPageRequest toGetSummaryPageRequest(
      PageRequest pageRequest, String userSub, String filterRaw) {
    return GetEmojiItemEntitlementSummaryPageRequest.of(pageRequest, userSub, filterRaw);
  }
}
