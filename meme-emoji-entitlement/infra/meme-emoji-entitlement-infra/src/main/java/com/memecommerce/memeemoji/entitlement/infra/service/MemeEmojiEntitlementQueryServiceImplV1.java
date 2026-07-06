package com.memecommerce.memeemoji.entitlement.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.entitlement.service.MemeEmojiEntitlementQueryServiceV1;
import com.memecommerce.memeemoji.entitlement.infra.repsitory.MemeEmojiEntitlementQueryRepositoryV1;
import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.query.GetMemeEmojiEntitlementSummaryPageQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementQueryServiceImplV1
    implements MemeEmojiEntitlementQueryServiceV1 {

  private final MemeEmojiEntitlementQueryRepositoryV1 adapter;

  @Override
  public PageResult<MemeEmojiEntitlementSnapshot> getSummaryPage(GetMemeEmojiEntitlementSummaryPageQuery query) {
    return adapter.getMySummaryPage(query);
  }
}
