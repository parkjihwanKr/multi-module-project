package com.memecommerce.file.domain.key.strategy;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.KeyHash;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

public interface KeyStrategy {

  /**
   * 업로드 key 생성 (presign 단계에서 사용)
   */
  String keyFor(String pubId, String filename);

  /**
   * 업로드 key 검증용 prefix 반환 (replaceRoleProof 같은 “클라가 준 key 검증”에서 사용)
   * - keyFor는 ymPath/randName 때문에 매번 달라지므로, 검증은 prefixFor로 해야 함
   */
  String prefixFor(String pubId);

  final String PUBLIC_ROOT  = "public";
  final String PRIVATE_ROOT = "private";

  static KeyStrategy defaultFor(String type, String productName) {
    String t = (type == null) ? "" : type.toLowerCase(Locale.ROOT).trim();

    if ((t.equals(FileConstant.PRODUCT_IMAGE) || t.equals(FileConstant.PRODUCT_CERT))
        && (productName == null || productName.isBlank())) {
      throw new IllegalArgumentException("productName is required for type: " + type);
    }

    return switch (t) {
      case FileConstant.PRODUCT_IMAGE      -> new ProductImageKeyStrategy(productName);
      case FileConstant.PRODUCT_CERT       -> new ProductCertKeyStrategy(productName);
      case FileConstant.ROLE_DOC           -> new RoleDocKeyStrategy();
      case FileConstant.POST_ASSET         -> new PostAssetKeyStrategy();
      case FileConstant.PROFILE_IMAGE      -> new ProfileImageKeyStrategy();
      case FileConstant.EMOJI_DRAFT_IMAGE  -> new EmojiDraftImageKeyStrategy();
      case FileConstant.EMOJI_PUBLIC_IMAGE -> new EmojiPublicImageKeyStrategy();
      default -> throw new FileCustomException(
          FileExceptionCode.UNSUPPORTED_TYPE, "Unsupported upload type: " + type);
    };
  }

  static String extOf(String filename) {
    if (filename == null) return null;
    String base = filename;
    int q = base.indexOf('?'); if (q >= 0) base = base.substring(0, q);
    int h = base.indexOf('#'); if (h >= 0) base = base.substring(0, h);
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

  // product sanitize 규칙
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
      return "%s/users/%s/profile/%s"
          .formatted(PUBLIC_ROOT, pubId, KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/users/%s/profile/".formatted(PUBLIC_ROOT, pubId);
    }
  }

  final class EmojiDraftImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/users/%s/emojis/drafts/%s/%s"
          .formatted(PRIVATE_ROOT, pubId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/users/%s/emojis/drafts/".formatted(PRIVATE_ROOT, pubId);
    }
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
          .formatted(PUBLIC_ROOT, pubId, hashProductName,
              KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);
      return "%s/users/%s/products/%s/images/".formatted(PUBLIC_ROOT, pubId, hashProductName);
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
          .formatted(PRIVATE_ROOT, pubId, hashProductName,
              KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      String normalized = KeyStrategy.sanitizeProductName(productName);
      String hashProductName = KeyHash.hashId(normalized, PEPPER_ENV, 10);
      return "%s/certs/users/%s/products/%s/".formatted(PRIVATE_ROOT, pubId, hashProductName);
    }
  }

  final class RoleDocKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String pubId, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/roles/users/%s/credentials/%s/%s"
          .formatted(PRIVATE_ROOT, pubId, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }

    @Override
    public String prefixFor(String pubId) {
      return "%s/roles/users/%s/credentials/".formatted(PRIVATE_ROOT, pubId);
    }
  }
}
