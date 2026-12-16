package com.memecommerce.file.domain.key.strategy;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.KeyHash;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

public interface KeyStrategy {

  String keyFor(String pubId, String filename);

  String prefixFor(String pubId);

  boolean isPublic();

  String PUBLIC_ROOT = "public";
  String PRIVATE_ROOT = "private";

  static KeyStrategy defaultFor(String type, String productName) {
    if (type == null || type.isBlank()) {
      throw new FileCustomException(
          FileExceptionCode.UNSUPPORTED_TYPE, "Unsupported upload type: " + type);
    }

    String normalizedType = type.trim().toLowerCase(Locale.ROOT);
    return switch (normalizedType) {
      case "product-image" -> new ProductImageKeyStrategy(productName);
      case "product-cert" -> new ProductCertKeyStrategy(productName);
      case "role-doc" -> new RoleDocKeyStrategy();
      case "post-asset" -> new PostAssetKeyStrategy();
      case "profile-image" -> new ProfileImageKeyStrategy();
      case "emoji-draft-image" -> new EmojiDraftImageKeyStrategy();
      case "emoji-image", "emoji-public-image" -> new EmojiPublicImageKeyStrategy();
      case "meme-emoji-image" -> new MemeEmojiImageKeyStrategy();
      case "promotion-image" -> new PromotionImageKeyStrategy();
      default ->
          throw new FileCustomException(
              FileExceptionCode.UNSUPPORTED_TYPE, "Unsupported upload type: " + type);
    };
  }

  static KeyStrategy defaultFor(FileType type, String productName) {
    if (type == null) {
      throw new FileCustomException(
          FileExceptionCode.UNSUPPORTED_TYPE, "Unsupported upload type: null");
    }

    return switch (type) {
      case PRODUCT_IMAGE -> new ProductImageKeyStrategy(productName);
      case PRODUCT_CERT -> new ProductCertKeyStrategy(productName);
      case ROLE_DOC -> new RoleDocKeyStrategy();
      case POST_ASSET -> new PostAssetKeyStrategy();
      case PROFILE_IMAGE -> new ProfileImageKeyStrategy();
      case EMOJI_DRAFT_IMAGE -> new EmojiDraftImageKeyStrategy();
      case EMOJI_IMAGE -> new EmojiPublicImageKeyStrategy();
      case MEME_EMOJI_IMAGE -> new MemeEmojiImageKeyStrategy();
      case PROMOTION_IMAGE -> new PromotionImageKeyStrategy();
    };
  }

  static String extOf(String filename) {
    if (filename == null) return null;
    String base = filename;
    int q = base.indexOf('?');
    if (q >= 0) base = base.substring(0, q);
    int h = base.indexOf('#');
    if (h >= 0) base = base.substring(0, h);
    int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
    if (slash >= 0) base = base.substring(slash + 1);
    int dot = base.lastIndexOf('.');
    if (dot < 0 || dot == base.length() - 1) return null;
    return base.substring(dot + 1).toLowerCase(Locale.ROOT);
  }

  static String ymPath() {
    return YearMonth.now(ZoneOffset.UTC).toString().replace("-", "/");
  }

  static String randName(String ext) {
    return (ext == null || ext.isBlank())
        ? UUID.randomUUID().toString()
        : UUID.randomUUID() + "." + ext;
  }

  static String sanitizeProductName(String raw) {
    if (raw == null) return "";
    String s = raw.trim().toLowerCase(Locale.ROOT);
    s = s.replaceAll("\\s+", " ");
    s = s.replace("/", " ").replace("\\", " ");
    s = s.replaceAll("[^a-z0-9\\- _]", "");
    s = s.trim().replaceAll("\\s+", "_");
    return s;
  }

  final class ProfileImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/users/%s/profile/%s".formatted(PRIVATE_ROOT, pubId, KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/users/%s/profile/".formatted(PRIVATE_ROOT, pubId);
    }

    @Override
    public boolean isPublic() {
      return false;
    }
  }

  final class EmojiDraftImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/users/%s/emojis/drafts/%s/%s"
          .formatted(PUBLIC_ROOT, pubId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/users/%s/emojis/drafts/".formatted(PUBLIC_ROOT, pubId);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  static String uuidWithOriginalFilename(String filename) {
    String base = filename == null ? "" : filename.trim();
    int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
    if (slash >= 0) base = base.substring(slash + 1);
    base = base.replaceAll("[^\\p{L}\\p{N}._() -]", "_").trim();
    if (base.isBlank()) base = "file";
    if (base.length() > 180) base = base.substring(0, 180);
    return UUID.randomUUID() + "_" + base;
  }

  final class EmojiPublicImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String emojiId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/emojis/%s/%s/%s"
          .formatted(PUBLIC_ROOT, emojiId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String emojiId) {
      return "%s/emojis/%s/".formatted(PUBLIC_ROOT, emojiId);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  final class PostAssetKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/images/posts/%s/%s/%s"
          .formatted(PUBLIC_ROOT, pubId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/images/posts/%s/".formatted(PUBLIC_ROOT, pubId);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  final class MemeEmojiImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String memeEmojiId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/meme-emojis/%s/%s/%s"
          .formatted(PUBLIC_ROOT, memeEmojiId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String memeEmojiId) {
      return "%s/meme-emojis/%s/".formatted(PUBLIC_ROOT, memeEmojiId);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  final class PromotionImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      return "%s/users/%s/promotions/%s/%s"
          .formatted(
              PUBLIC_ROOT,
              pubId,
              KeyStrategy.ymPath(),
              KeyStrategy.randName(KeyStrategy.extOf(filename)));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/users/%s/promotions/".formatted(PUBLIC_ROOT, pubId);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  final class ProductImageKeyStrategy implements KeyStrategy {
    private static final String PEPPER_ENV = "KEYHASH_PEPPER";
    private final String productName;

    public ProductImageKeyStrategy(String productName) {
      this.productName = productName;
    }

    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);

      return "%s/users/%s/products/%s/images/%s/%s"
          .formatted(
              PUBLIC_ROOT, pubId, hashProductName, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);
      return "%s/users/%s/products/%s/images/".formatted(PUBLIC_ROOT, pubId, hashProductName);
    }

    @Override
    public boolean isPublic() {
      return true;
    }
  }

  final class ProductCertKeyStrategy implements KeyStrategy {
    private static final String PEPPER_ENV = "KEYHASH_PEPPER";
    private final String productName;

    public ProductCertKeyStrategy(String productName) {
      this.productName = productName;
    }

    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);

      return "%s/certs/users/%s/products/%s/%s/%s"
          .formatted(
              PRIVATE_ROOT,
              pubId,
              hashProductName,
              KeyStrategy.ymPath(),
              KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);
      return "%s/certs/users/%s/products/%s/".formatted(PRIVATE_ROOT, pubId, hashProductName);
    }

    @Override
    public boolean isPublic() {
      return false;
    }
  }

  final class RoleDocKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      return "%s/roles/users/%s/credentials/%s/%s"
          .formatted(
              PRIVATE_ROOT,
              pubId,
              KeyStrategy.ymPath(),
              KeyStrategy.uuidWithOriginalFilename(filename));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/roles/users/%s/credentials/".formatted(PRIVATE_ROOT, pubId);
    }

    @Override
    public boolean isPublic() {
      return false;
    }
  }
}
