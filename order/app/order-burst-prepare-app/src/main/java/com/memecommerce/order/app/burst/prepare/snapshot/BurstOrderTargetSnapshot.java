package com.memecommerce.order.app.burst.prepare.snapshot;

import com.memecommerce.order.domain.entity.OrderType;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class BurstOrderTargetSnapshot {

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
  public BurstOrderTargetSnapshot(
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

  public static BurstOrderTargetSnapshot of(
      String productId, BigDecimal price, String status, String name, String description, String ownerSub){
    return BurstOrderTargetSnapshot.builder()
        .targetId(productId)
        .targetType(OrderType.PRODUCT)
        .price(price)
        .status(status)
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .build();
  }

  public boolean requiresInventoryReservation() {
    return targetType == OrderType.PRODUCT;
  }

  public boolean requiresShippingInfo() {
    return targetType == OrderType.PRODUCT;
  }

}
