package com.memecommerce.order.app.prepare;

import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ItemTargetSnapshot {

  private final String targetId;
  private final OrderType targetType;
  private final BigDecimal price;
  private final String name;
  private final String description;
  private final String coverImageKey;
  private final String ownerSub;
  private final String ownerNickname;
  private final String status;

  @Builder
  public ItemTargetSnapshot(
      String targetId,
      OrderType targetType,
      BigDecimal price,
      String name,
      String description,
      String coverImageKey,
      String ownerSub,
      String ownerNickname,
      String status) {
    this.status = status;
    this.targetId = targetId;
    this.targetType = targetType;
    this.price = price;
    this.name = name;
    this.description = description;
    this.coverImageKey = coverImageKey;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
  }

  public static ItemTargetSnapshot of(
      String productId, BigDecimal price, String status, String name, String description, String ownerSub){
    return ItemTargetSnapshot.builder()
        .targetId(productId)
        .targetType(OrderType.PRODUCT)
        .price(price)
        .status(status)
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .build();
  }

  public static ItemTargetSnapshot fromPromotionPaymentSnapshot(
      PromotionPaymentSnapshot promotionSnapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(promotionSnapshot.promotionId())
        .targetType(OrderType.PROMOTION_REGISTRATION)
        .price(promotionSnapshot.promotionFee())
        .name(promotionSnapshot.title())
        .description(promotionSnapshot.description())
        .ownerSub(promotionSnapshot.ownerSub())
        .build();
  }

  public ItemTargetSnapshot withOwnerNickname(String ownerNickname) {
    return ItemTargetSnapshot.builder()
        .targetId(targetId)
        .targetType(targetType)
        .price(price)
        .name(name)
        .description(description)
        .coverImageKey(coverImageKey)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .status(status)
        .build();
  }

  public boolean requiresInventoryReservation() {
    return targetType == OrderType.PRODUCT;
  }

  public boolean requiresShippingInfo() {
    return targetType == OrderType.PRODUCT;
  }

}
