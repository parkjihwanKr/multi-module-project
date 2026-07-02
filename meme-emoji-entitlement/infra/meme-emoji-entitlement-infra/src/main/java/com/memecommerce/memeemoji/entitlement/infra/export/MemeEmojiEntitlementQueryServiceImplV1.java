package com.memecommerce.memeemoji.entitlement.infra.export;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.entitlement.export.MemeEmojiEntitlementQueryOutboundPortV1;
import com.memecommerce.memeemoji.entitlement.infra.repsitory.MemeEmojiEntitlementQueryRepositoryV1;
import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.query.GetMemeEmojiEntitlementSummaryPageQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementQueryServiceImplV1
    implements MemeEmojiEntitlementQueryOutboundPortV1 {

  private final MemeEmojiEntitlementQueryRepositoryV1 adapter;

  @Override
  public PageResult<MemeEmojiEntitlementSnapshot> getSummaryPage(GetMemeEmojiEntitlementSummaryPageQuery query) {
    return adapter.getMySummaryPage(query);
  }
}
