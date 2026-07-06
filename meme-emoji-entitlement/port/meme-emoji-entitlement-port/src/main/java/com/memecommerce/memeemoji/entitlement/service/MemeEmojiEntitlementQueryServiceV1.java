package com.memecommerce.memeemoji.entitlement.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.query.GetMemeEmojiEntitlementSummaryPageQuery;

public interface MemeEmojiEntitlementQueryServiceV1 {
  PageResult<MemeEmojiEntitlementSnapshot> getSummaryPage(GetMemeEmojiEntitlementSummaryPageQuery query);
}
