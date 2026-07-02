package com.memecommerce.emoji.item.entitlement.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementQueryRepositoryImplV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryServiceV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.GetEmojiItemEntitlementSummaryPageQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiItemEntitlementQueryServiceImplV1 implements EmojiItemEntitlementQueryServiceV1 {

  private final EmojiItemEntitlementQueryRepositoryImplV1 queryRepository;

  @Override
  public PageResult<EmojiItemEntitlement> getMySummaryPage(
      GetEmojiItemEntitlementSummaryPageQuery query) {
    return queryRepository.getMySummaryPage(query);
  }
}

