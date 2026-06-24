package com.memecommerce.promotion.app.support;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PromotionTargetResolver {
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;

  public PromotionTargetSnapshot get(PromotionTargetType type, String targetId) {
    return switch (type) {
      case PRODUCT -> product(targetId);
      case MEME_EMOJI_PACK -> memeEmojiPack(targetId);
      case EMOJI_PACK -> emojiPack(targetId);
    };
  }

  private PromotionTargetSnapshot product(String targetId) {
    ProductSnapshot product = productQueryOutboundPort.getSnapshotById(targetId);
    ProductSalesSnapshot sales = productQueryOutboundPort.getOnSalesSnapshot(targetId);
    return PromotionTargetSnapshot.of(
        PromotionTargetType.PRODUCT,
        product.getId(),
        product.getOwnerSub(),
        product.getName(),
        product.getViewCount(),
        sales.getSaleStartAt(),
        sales.getSaleEndAt());
  }

  private PromotionTargetSnapshot memeEmojiPack(String targetId) {
    MemeEmojiPackSnapshot snapshot = memeEmojiQueryOutboundPort.getSnapshotById(targetId);
    return PromotionTargetSnapshot.of(
        PromotionTargetType.MEME_EMOJI_PACK,
        snapshot.getId(),
        snapshot.getOwnerSub(),
        snapshot.getName(),
        null,
        null,
        null);
  }

  private PromotionTargetSnapshot emojiPack(String targetId) {
    EmojiPackSnapshot snapshot = emojiQueryOutboundPort.getSnapshotById(targetId);
    return PromotionTargetSnapshot.of(
        PromotionTargetType.EMOJI_PACK,
        snapshot.getId(),
        snapshot.getOwnerSub(),
        snapshot.getName(),
        null,
        null,
        null);
  }
}
