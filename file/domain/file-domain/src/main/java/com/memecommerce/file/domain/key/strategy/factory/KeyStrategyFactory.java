package com.memecommerce.file.domain.key.strategy.factory;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.key.strategy.utils.KeyStrategyUtils;
import com.memecommerce.file.domain.key.strategy.post.PostAssetFileKeyStrategy;
import com.memecommerce.file.domain.key.strategy.post.PostAssetImageKeyStrategy;
import com.memecommerce.file.domain.key.strategy.product.ProductCertKeyStrategy;
import com.memecommerce.file.domain.key.strategy.product.ProductImageKeyStrategy;
import com.memecommerce.file.domain.key.strategy.user.ProfileImageKeyStrategy;
import com.memecommerce.file.domain.key.strategy.user.RoleDocKeyStrategy;
import com.memecommerce.file.domain.key.strategy.emoji.EmojiDraftImageKeyStrategy;
import com.memecommerce.file.domain.key.strategy.emoji.EmojiPublicImageKeyStrategy;

public final class KeyStrategyFactory {

  private KeyStrategyFactory() {}

  public static KeyStrategy defaultFor(String type, String productName) {
    String normalizedType = KeyStrategyUtils.normalize(type);

    if ((FileConstant.PRODUCT_IMAGE.equals(normalizedType)
        || FileConstant.PRODUCT_CERT.equals(normalizedType))
        && KeyStrategyUtils.isBlank(productName)) {
      throw new IllegalArgumentException("productName is required for type: " + type);
    }

    return switch (normalizedType) {
      case FileConstant.PRODUCT_IMAGE -> new ProductImageKeyStrategy(productName);
      case FileConstant.PRODUCT_CERT -> new ProductCertKeyStrategy(productName);
      case FileConstant.ROLE_DOC -> new RoleDocKeyStrategy();
//      case FileConstant.POST_ASSET_IMAGE -> new PostAssetImageKeyStrategy();
//      case FileConstant.POST_ASSET_FILE -> new PostAssetFileKeyStrategy();
      case FileConstant.PROFILE_IMAGE -> new ProfileImageKeyStrategy();
      case FileConstant.EMOJI_DRAFT_IMAGE -> new EmojiDraftImageKeyStrategy();
      case FileConstant.EMOJI_PUBLIC_IMAGE -> new EmojiPublicImageKeyStrategy();
      default -> throw new FileCustomException(
          FileExceptionCode.UNSUPPORTED_TYPE,
          "Unsupported upload type: " + type);
    };
  }
}