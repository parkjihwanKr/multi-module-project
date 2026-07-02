package com.memecommerce.order.app.support;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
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

  @Builder
  public ItemTargetSnapshot(
      String targetId,
      OrderType targetType,
      BigDecimal price,
      String name,
      String description,
      String coverImageKey,
      String ownerSub) {
    this.targetId = targetId;
    this.targetType = targetType;
    this.price = price;
    this.name = name;
    this.description = description;
    this.coverImageKey = coverImageKey;
    this.ownerSub = ownerSub;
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

  public static ItemTargetSnapshot productSnapshot(ProductSnapshot productSnapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(productSnapshot.getId())
        .targetType(OrderType.PRODUCT)
        .price(productSnapshot.getPrice())
        .name(productSnapshot.getName())
        .description(productSnapshot.getDescription())
        .coverImageKey(productSnapshot.getCoverImageKey())
        .ownerSub(productSnapshot.getOwnerSub())
        .build();
  }

  public static ItemTargetSnapshot emojiPackSnapshot(EmojiPackSnapshot emojiPackSnapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(emojiPackSnapshot.getId())
        .targetType(OrderType.EMOJI)
        .price(emojiPackSnapshot.getPrice())
        .name(emojiPackSnapshot.getName())
        .description(emojiPackSnapshot.getDescription())
        .coverImageKey(emojiPackSnapshot.getPrimaryImageKey())
        .ownerSub(emojiPackSnapshot.getOwnerSub())
        .build();
  }

  public static ItemTargetSnapshot memeEmojiPackSnapshot(
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(memeEmojiPackSnapshot.getId())
        .targetType(OrderType.MEME_EMOJI)
        .price(memeEmojiPackSnapshot.getPrice())
        .name(memeEmojiPackSnapshot.getName())
        .description(memeEmojiPackSnapshot.getDescription())
        .coverImageKey(memeEmojiPackSnapshot.getPrimaryImageKey())
        .ownerSub(memeEmojiPackSnapshot.getOwnerSub())
        .build();
  }

  public boolean requiresInventoryReservation() {
    return targetType == OrderType.PRODUCT;
  }

  public boolean requiresShippingInfo() {
    return targetType == OrderType.PRODUCT;
  }
}
