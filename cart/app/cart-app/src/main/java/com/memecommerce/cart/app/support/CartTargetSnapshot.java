package com.memecommerce.cart.app.support;

import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CartTargetSnapshot {
  private final ProductSnapshot productSnapshot;
  private final EmojiPackSnapshot emojiPackSnapshot;
  private final MemeEmojiPackSnapshot memeEmojiPackSnapshot;

  @Builder
  public CartTargetSnapshot(
      ProductSnapshot productSnapshot, EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    if (productSnapshot == null
        && emojiPackSnapshot == null && memeEmojiPackSnapshot == null)
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_TARGET_SNAPSHOT);
    this.productSnapshot = productSnapshot;
    this.emojiPackSnapshot = emojiPackSnapshot;
    this.memeEmojiPackSnapshot = memeEmojiPackSnapshot;
  }

  public static CartTargetSnapshot productOf(ProductSnapshot productSnapshot){
    return CartTargetSnapshot.builder().productSnapshot(productSnapshot).build();
  }

  public static CartTargetSnapshot emojiOf(EmojiPackSnapshot emojiPackSnapshot){
    return CartTargetSnapshot.builder().emojiPackSnapshot(emojiPackSnapshot).build();
  }

  public static CartTargetSnapshot memeEmojiOf(MemeEmojiPackSnapshot memeEmojiPackSnapshot){
    return CartTargetSnapshot.builder()
        .memeEmojiPackSnapshot(memeEmojiPackSnapshot)
        .build();
  }

  public String getTitle() {
    if (productSnapshot != null) return productSnapshot.getName();
    if (emojiPackSnapshot != null) return emojiPackSnapshot.getName();
    return memeEmojiPackSnapshot.getName();
  }

  public String getThumbnailImageKey() {
    if (productSnapshot != null) return productSnapshot.getCoverImageKey();
    if (emojiPackSnapshot != null) return emojiPackSnapshot.getPrimaryImageKey();
    return memeEmojiPackSnapshot.getPrimaryImageKey();
  }

  public BigDecimal getUnitPrice() {
    if (productSnapshot != null) return productSnapshot.getPrice();
    if (memeEmojiPackSnapshot != null) return memeEmojiPackSnapshot.getPrice();
    return BigDecimal.ZERO;
  }

  public boolean matches(CartItemType itemType) {
    if (itemType == null) return false;
    return (itemType.isProduct() && productSnapshot != null)
        || (itemType.isEmoji() && emojiPackSnapshot != null)
        || (itemType.isMemeEmoji() && memeEmojiPackSnapshot != null);
  }
}
