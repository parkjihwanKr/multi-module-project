package com.memecommerce.emoji.entitlement.infra.event.export.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementQueryOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.snapshot.EmojiEntitlementSnapshot;
import com.memecommerce.emoji.entitlement.export.usecase.query.GetEmojiEntitlementSummaryPageQuery;
import com.memecommerce.emoji.entitlement.infra.event.export.repository.EmojiEntitlementQueryDdbAdapterV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiEntitlementQueryOutboundPortImplV1
    implements EmojiEntitlementQueryOutboundPortV1 {

  private final EmojiEntitlementQueryDdbAdapterV1 adapter;

  @Override
  public PageResult<EmojiEntitlementSnapshot> getMySummaryPage(
      GetEmojiEntitlementSummaryPageQuery query){
    PageResult<EmojiEntitlement> entitlementPage = adapter.getMySummaryPage(query);
    return entitlementPage.mapItems(EmojiEntitlementQueryOutboundPortImplV1::toSnapshot);
  }

  private static EmojiEntitlementSnapshot toSnapshot(EmojiEntitlement entitlement) {
    return EmojiEntitlementSnapshot.of(
        entitlement.getId(),
        entitlement.getUserSub(),
        entitlement.getEmojiPackId(),
        entitlement.getOrderId(),
        entitlement.getPaymentId(),
        entitlement.getStatus() == null ? null : entitlement.getStatus().getCode(),
        EmojiEntitlementSnapshot.isoInstant(entitlement.getPurchasedAt()),
        EmojiEntitlementSnapshot.isoInstant(entitlement.getRefundRequestedAt()),
        EmojiEntitlementSnapshot.isoInstant(entitlement.getRefundedAt()),
        entitlement.getEmojiPackRefundReason() == null
            ? null
            : entitlement.getEmojiPackRefundReason().getCode(),
        entitlement.getIdempotencyKey(),
        null);
  }
}
