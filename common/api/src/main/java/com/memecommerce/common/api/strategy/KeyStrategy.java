package com.memecommerce.common.api.strategy;

import com.memecommerce.common.api.utils.KeyHash;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

public interface KeyStrategy {

  /** 주어진 사용자와 파일명으로 S3 object key 생성 */
  String keyFor(String userOrNickname, String filename);
  String PUBLIC_ROOT  = "public";
  String PRIVATE_ROOT = "private";

  /** 업로드 type에 맞는 기본 KeyStrategy 제공 */
  static KeyStrategy defaultFor(String type, String productName) {
    String t = (type == null) ? "" : type.toLowerCase(Locale.ROOT).trim();

    // 상품 연관 타입은 productName 필수
    if ((t.equals("product-image") || t.equals("product-cert"))
        && (productName == null || productName.isBlank())) {
      throw new IllegalArgumentException("productName is required for type: " + type);
    }

    return switch (t) {
      case "product-image" -> new ProductImageKeyStrategy(productName);
      case "product-cert"  -> new ProductCertKeyStrategy(productName);
      case "role-doc"      -> new RoleDocKeyStrategy();
      case "post-asset"    -> new PostAssetKeyStrategy();
      case "profile-image" -> new ProfileImageKeyStrategy();
      default -> throw new IllegalArgumentException("Unsupported upload type: " + type);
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
    // "2025/11"
    return YearMonth.now(ZoneOffset.UTC).toString().replace("-", "/");
  }

  static String randName(String ext) {
    return (ext == null || ext.isBlank())
        ? UUID.randomUUID().toString()
        : UUID.randomUUID() + "." + ext;
  }

  /** 공개: 프로필 이미지 → public/images/profiles/{sub}/{UUID}.{ext} */
  final class ProfileImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String sub, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/images/profiles/%s/%s"
          .formatted(PUBLIC_ROOT, sub, KeyStrategy.randName(ext));
    }
  }

  /** 공개: 포스트 첨부(이미지 등) → public/images/posts/{sub}/{YYYY}/{MM}/{UUID}.{ext} */
  final class PostAssetKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String sub, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/images/posts/%s/%s/%s"
          .formatted(PUBLIC_ROOT, sub, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }

  /** 공개: 상품 이미지(썸네일 등)
   *  public/users/{hashNickname}/products/{hashProductName}/images/{YYYY}/{MM}/{UUID}.{ext} */
  final class ProductImageKeyStrategy implements KeyStrategy {
    private static final String PEPPER_ENV = "KEYHASH_PEPPER";
    private final String productName;
    public ProductImageKeyStrategy(String productName) {
      this.productName = productName;
    }

    @Override
    public String keyFor(String nickname, String filename) {
      String ext = KeyStrategy.extOf(filename);
      String hashNickname
          = KeyHash.hashId(nickname, PEPPER_ENV, 10);
      String hashProductName
          = KeyHash.hashId(productName, PEPPER_ENV, 10);

      return "%s/users/%s/products/%s/images/%s/%s"
          .formatted(PUBLIC_ROOT, hashNickname, hashProductName,
              KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }

  /** 비공개: 상품 증명서
   * private/certs/users/{hashNickname}/products/{hashProductName}/{YYYY}/{MM}/{UUID}.{ext} */
  final class ProductCertKeyStrategy implements KeyStrategy {
    private static final String PEPPER_ENV = "KEYHASH_PEPPER";
    private final String productName;
    public ProductCertKeyStrategy(String productName) {
      this.productName = productName;
    }
   @Override
    public String keyFor(String nickname, String filename) {
     String ext = KeyStrategy.extOf(filename);
     String hashNickname
         = KeyHash.hashId(nickname, PEPPER_ENV, 10);
     String hashProductName
         = KeyHash.hashId(productName, PEPPER_ENV, 10);

      return "%s/certs/users/%s/products/%s/%s/%s"
          .formatted(PRIVATE_ROOT, hashNickname, hashProductName,
              KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }

  /** 비공개: 역할 증빙 문서 → private/roles/users/{nickname}/credentials/{YYYY}/{MM}/{UUID}.{ext} */
  final class RoleDocKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String nickname, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "%s/roles/users/%s/credentials/%s/%s"
          .formatted(PRIVATE_ROOT, nickname, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }
}
