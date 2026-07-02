package com.memecommerce.emoji.item.entitlement.port;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.GetEmojiItemEntitlementSummaryPageQuery;

public interface EmojiItemEntitlementQueryServiceV1 {
  PageResult<EmojiItemEntitlement> getMySummaryPage(GetEmojiItemEntitlementSummaryPageQuery query);
}
