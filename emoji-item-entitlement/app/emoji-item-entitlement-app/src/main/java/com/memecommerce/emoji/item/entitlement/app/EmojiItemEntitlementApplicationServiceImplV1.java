package com.memecommerce.emoji.item.entitlement.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.contract.app.EmojiItemEntitlementApplicationServiceV1;
import com.memecommerce.emoji.item.entitlement.contract.usecase.request.GetEmojiItemEntitlementSummaryPageRequest;
import com.memecommerce.emoji.item.entitlement.contract.usecase.response.GetEmojiItemEntitlementSummaryPageResponse;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryServiceV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.EmojiItemEntitlementFilter;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.GetEmojiItemEntitlementSummaryPageQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiItemEntitlementApplicationServiceImplV1
    implements EmojiItemEntitlementApplicationServiceV1 {

  private final EmojiItemEntitlementQueryServiceV1 queryService;

  @Override
  public PageResult<GetEmojiItemEntitlementSummaryPageResponse> getMySummaryPage(
      GetEmojiItemEntitlementSummaryPageRequest request) {
    PageResult<EmojiItemEntitlement> emojiItemPage =
        queryService.getMySummaryPage(
            GetEmojiItemEntitlementSummaryPageQuery.of(
                request.getPageRequest(),
                request.getUserSub(),
                toPortFilter(request.getFilter())));

    return emojiItemPage.mapItems(
        entitlement ->
            GetEmojiItemEntitlementSummaryPageResponse.of(
                entitlement.getId(),
                entitlement.getUserSub(),
                entitlement.getItemType() == null ? null : entitlement.getItemType().getCode(),
                entitlement.getItemId(),
                entitlement.getEntitlementId(),
                entitlement.getOrderId(),
                entitlement.getPaymentId(),
                entitlement.getStatus() == null ? null : entitlement.getStatus().getCode(),
                entitlement.getName(),
                entitlement.getDescription(),
                entitlement.getPrimaryImageKey(),
                entitlement.getOwnerSub(),
                entitlement.getOwnerNickname(),
                entitlement.getPurchasedAt(),
                entitlement.getRefundRequestedAt(),
                entitlement.getRefundedAt()));
  }

  private static EmojiItemEntitlementFilter toPortFilter(String filter) {
    return EmojiItemEntitlementFilter.from(filter);
  }
}