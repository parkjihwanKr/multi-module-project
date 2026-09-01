package com.memecommerce.emoji.item.entitlement.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.item.entitlement.contract.app.EmojiItemEntitlementApplicationServiceV1;
import com.memecommerce.emoji.item.entitlement.contract.usecase.request.GetEmojiItemEntitlementSummaryPageRequest;
import com.memecommerce.emoji.item.entitlement.contract.usecase.response.GetEmojiItemEntitlementSummaryPageResponse;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryServiceV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.EmojiItemEntitlementFilter;
import com.memecommerce.emoji.item.entitlement.port.usecase.query.GetEmojiItemEntitlementSummaryPageQuery;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiItemEntitlementApplicationServiceImplV1
    implements EmojiItemEntitlementApplicationServiceV1 {

  private final EmojiItemEntitlementQueryServiceV1 queryService;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;

  @Override
  public PageResult<GetEmojiItemEntitlementSummaryPageResponse> getMySummaryPage(
      GetEmojiItemEntitlementSummaryPageRequest request) {
    PageResult<EmojiItemEntitlement> emojiItemPage =
        queryService.getMySummaryPage(
            GetEmojiItemEntitlementSummaryPageQuery.of(
                request.getPageRequest(),
                request.getUserSub(),
                toPortType(request.getType()),
                request.getIsDerivative()));

    if (request.getIsDerivative() != null) {
      emojiItemPage = filterByDerivative(emojiItemPage, request.getIsDerivative());
    }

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
                entitlement.getEmojiItemCoverImageKey(),
                entitlement.getEmojiItemImageKeyList(),
                entitlement.getOwnerSub(),
                entitlement.getOwnerNickname(),
                entitlement.getPurchasedAt(),
                entitlement.getRefundRequestedAt(),
                entitlement.getRefundedAt()));
  }

  private static EmojiItemEntitlementFilter toPortType(String type) {
    return EmojiItemEntitlementFilter.from(type);
  }

  private PageResult<EmojiItemEntitlement> filterByDerivative(
      PageResult<EmojiItemEntitlement> page,
      boolean isDerivative) {
    Set<String> itemIds = page.getItems().stream()
        .map(EmojiItemEntitlement::getItemId)
        .filter(itemId -> itemId != null && !itemId.isBlank())
        .collect(java.util.stream.Collectors.toSet());
    if (itemIds.isEmpty()) {
      return PageResult.of(List.of(), page.getNextCursor(), page.isHasMore());
    }

    Map<String, EmojiPackSnapshot> emojiById = emojiQueryOutboundPort.getByIds(itemIds);
    List<EmojiItemEntitlement> filteredItems = page.getItems().stream()
        .filter(entitlement -> {
          EmojiPackSnapshot emoji = emojiById.get(entitlement.getItemId());
          return emoji != null && emoji.isDerivative() == isDerivative;
        })
        .toList();
    return PageResult.of(filteredItems, page.getNextCursor(), page.isHasMore());
  }
}
