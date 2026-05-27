package com.memecommerce.cart.app.support;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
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
}
