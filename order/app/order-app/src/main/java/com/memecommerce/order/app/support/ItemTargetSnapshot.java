package com.memecommerce.order.app.support;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ItemTargetSnapshot {

  private final ProductSnapshot productSnapshot;
  private final EmojiPackSnapshot emojiPackSnapshot;
  private final MemeEmojiPackSnapshot memeEmojiPackSnapshot;

  @Builder
  public ItemTargetSnapshot(
      ProductSnapshot productSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {

    validateExactlyOneSnapshot(productSnapshot, emojiPackSnapshot, memeEmojiPackSnapshot);
    this.productSnapshot = productSnapshot;
    this.emojiPackSnapshot = emojiPackSnapshot;
    this.memeEmojiPackSnapshot = memeEmojiPackSnapshot;
  }

  private static void validateExactlyOneSnapshot(
      ProductSnapshot productSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    int nonNullCount = 0;
    if (productSnapshot != null) {
      nonNullCount++;
    }
    if (emojiPackSnapshot != null) {
      nonNullCount++;
    }
    if (memeEmojiPackSnapshot != null) {
      nonNullCount++;
    }

    if (nonNullCount != 1) {
      throw new IllegalArgumentException("ItemTargetSnapshot은 하나의 target snapshot만 가질 수 있습니다.");
    }
  }

  public static ItemTargetSnapshot productSnapshot(ProductSnapshot productSnapshot){
    return ItemTargetSnapshot.builder()
        .productSnapshot(productSnapshot)
        .build();
  }

  public static ItemTargetSnapshot emojiPackSnapshot(EmojiPackSnapshot emojiPackSnapshot){
    return ItemTargetSnapshot.builder()
        .emojiPackSnapshot(emojiPackSnapshot)
        .build();
  }

  public static ItemTargetSnapshot memeEmojiPackSnapshot(MemeEmojiPackSnapshot memeEmojiPackSnapshot){
    return ItemTargetSnapshot.builder()
        .memeEmojiPackSnapshot(memeEmojiPackSnapshot)
        .build();
  }

  public OrderType getTargetType() {
    if (productSnapshot != null) {
      return OrderType.PRODUCT;
    }
    if (emojiPackSnapshot != null) {
      return OrderType.EMOJI;
    }
    return OrderType.MEME_EMOJI;
  }

  public String getTargetId() {
    if (productSnapshot != null) {
      return productSnapshot.getId();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getId();
    }
    return memeEmojiPackSnapshot.getId();
  }

  public BigDecimal getPrice() {
    if (productSnapshot != null) {
      return productSnapshot.getPrice();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getPrice();
    }
    return memeEmojiPackSnapshot.getPrice();
  }

  public String getName() {
    if (productSnapshot != null) {
      return productSnapshot.getName();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getName();
    }
    return memeEmojiPackSnapshot.getName();
  }

  public String getDescription() {
    if (productSnapshot != null) {
      return productSnapshot.getDescription();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getDescription();
    }
    return memeEmojiPackSnapshot.getDescription();
  }

  public String getCoverImageKey() {
    if (productSnapshot != null) {
      return productSnapshot.getCoverImageKey();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getPrimaryImageKey();
    }
    return memeEmojiPackSnapshot.getPrimaryImageKey();
  }

  public String getOwnerSub() {
    if (productSnapshot != null) {
      return productSnapshot.getOwnerSub();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getOwnerSub();
    }
    return memeEmojiPackSnapshot.getOwnerSub();
  }

  public boolean requiresInventoryReservation() {
    return productSnapshot != null;
  }

  public boolean requiresShippingInfo() {
    return productSnapshot != null;
  }
}
