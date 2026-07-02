package com.memecommerce.emoji.entitlement.export.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.entitlement.export.snapshot.EmojiEntitlementSnapshot;
import com.memecommerce.emoji.entitlement.export.usecase.query.GetEmojiEntitlementSummaryPageQuery;

public interface EmojiEntitlementQueryOutboundPortV1 {
  PageResult<EmojiEntitlementSnapshot> getMySummaryPage(
      GetEmojiEntitlementSummaryPageQuery query);
}
