package com.memecommerce.emoji.item.entitlement.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.contract.usecase.request.GetEmojiItemEntitlementSummaryPageRequest;
import com.memecommerce.emoji.item.entitlement.contract.usecase.response.GetEmojiItemEntitlementSummaryPageResponse;

public interface EmojiItemEntitlementApplicationServiceV1 {
  PageResult<GetEmojiItemEntitlementSummaryPageResponse> getMySummaryPage(
      GetEmojiItemEntitlementSummaryPageRequest request);
}
