package com.memecommerce.order.app.prepare;

import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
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

  @Builder
  public ItemTargetSnapshot(
      String targetId,
      OrderType targetType,
      BigDecimal price,
      String name,
      String description,
      String coverImageKey,
      String ownerSub,
      String ownerNickname) {
    this.targetId = targetId;
    this.targetType = targetType;
    this.price = price;
    this.name = name;
    this.description = description;
    this.coverImageKey = coverImageKey;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
  }

  public static ItemTargetSnapshot requestSnapshot(
      String targetId, String targetType, BigDecimal price) {
    return ItemTargetSnapshot.builder()
        .targetId(targetId)
        .targetType(
            OrderType.findByCodeOrName(targetType)
                .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND)))
        .price(price)
        .build();
  }

  public static ItemTargetSnapshot fromCatalogSnapshot(CommerceCatalogSnapshot catalogSnapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(catalogSnapshot.getTargetId())
        .targetType(OrderType.findByCodeOrName(catalogSnapshot.getTargetType())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND)))
        .price(catalogSnapshot.getPrice())
        .name(catalogSnapshot.getName())
        .description(catalogSnapshot.getDescription())
        .coverImageKey(catalogSnapshot.getThumbnailImageKey())
        .ownerSub(catalogSnapshot.getOwnerSub())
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
        .build();
  }

  public boolean requiresInventoryReservation() {
    return targetType == OrderType.PRODUCT;
  }

  public boolean requiresShippingInfo() {
    return targetType == OrderType.PRODUCT;
  }
}
