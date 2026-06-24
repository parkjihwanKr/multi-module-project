package com.memecommerce.cart.port.usecase.response;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCartSummaryPageResponse {
  private final String id;
  private final String userSub;
  private final String itemType;
  private final String itemId;
  private final String title;
  private final String thumbnailImageKey;
  private final long quantity;
  private final String unitPrice;
  private final String totalPrice;
  private final boolean selected;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetCartSummaryPageResponse(
      String id,
      String userSub,
      CartItemType itemType,
      String itemId,
      String title,
      String thumbnailImageKey,
      long quantity,
      String unitPrice,
      String totalPrice,
      boolean selected,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.itemType = itemType.getCode();
    this.itemId = itemId;
    this.title = title;
    this.thumbnailImageKey = thumbnailImageKey;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
    this.selected = selected;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }

  public static GetCartSummaryPageResponse from(Cart cart) {
    return GetCartSummaryPageResponse.builder()
        .id(cart.getId())
        .userSub(cart.getUserSub())
        .itemType(cart.getItemType())
        .itemId(cart.getItemId())
        .title(cart.getTitle())
        .thumbnailImageKey(cart.getThumbnailImageKey())
        .quantity(cart.getQuantity())
        .unitPrice(cart.getUnitPrice().toPlainString())
        .totalPrice(cart.getTotalPrice().toPlainString())
        .selected(cart.isSelected())
        .createdAt(cart.getCreatedAt())
        .updatedAt(cart.getUpdatedAt())
        .build();
  }

  public static PageResult<GetCartSummaryPageResponse> listOf(PageResult<Cart> pageResult) {
    if (pageResult == null) return PageResult.empty();
    return pageResult.mapItems(GetCartSummaryPageResponse::from);
  }
}
