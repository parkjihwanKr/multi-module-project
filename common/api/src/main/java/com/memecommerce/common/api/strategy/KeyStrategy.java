package com.memecommerce.common.api.strategy;

import com.memecommerce.common.api.utils.ProductKeyUtil;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

public interface KeyStrategy {

  /** 주어진 사용자와 파일명으로 S3 object key 생성 */
  String keyFor(String sub, String filename);

  /** 업로드 type에 맞는 기본 KeyStrategy 제공 */
  static KeyStrategy defaultFor(String type, String productName) {
    String t = (type == null) ? "" : type.toLowerCase(Locale.ROOT).trim();
    if((type.equals("profile-image") || type.equals("profile-cert"))
        && (productName == null || productName.isBlank()))
      throw new IllegalArgumentException(
          "product type은 productName을 입력 받아야합니다.");
    return switch (t) {
      case "product-image" -> new ProductImageKeyStrategy(productName);
      case "product-cert"  -> new ProductCertKeyStrategy(productName);
      case "role-doc"      -> new RoleDocKeyStrategy();
      case "post-asset"    -> new PostAssetKeyStrategy();
      case "profile-image" -> new ProfileImageKeyStrategy();
      default ->
          throw new IllegalArgumentException("Unsupported upload type: " + type);
    };
  }

  // ----- 공통 유틸 -----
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
    return YearMonth.now(ZoneOffset.UTC).toString().replace("-", "/"); // "2025/10"
  }

  static String randName(String ext) {
    return ext == null ? UUID.randomUUID().toString() : UUID.randomUUID() + "." + ext;
  }

  // ----- 타입별 기본 전략 -----

  /** 권한 증빙 문서: users/{your_nickname}/roles/credentials/{YYYY}/{MM}/{UUID}.{ext} */
  final class RoleDocKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String nickname, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "users/%s/roles/credentials/%s/%s"
          .formatted(nickname, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }
  /** 게시글 첨부(이미지·파일): images/posts/{sub}/{YYYY}/{MM}/{UUID}.{ext} */
  final class PostAssetKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String sub, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "images/posts/%s/%s/%s".formatted(sub, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }

  /** 프로필 이미지: images/profiles/{sub}/{UUID}.{ext} */
  final class ProfileImageKeyStrategy implements KeyStrategy {
    @Override
    public String keyFor(String sub, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "images/profiles/%s/%s".formatted(sub, KeyStrategy.randName(ext));
    }
  }

  final class ProductImageKeyStrategy implements KeyStrategy {
    private final String slug;
    ProductImageKeyStrategy(String productName) { this.slug = ProductKeyUtil.slug(productName); }
    @Override
    public String keyFor(String nickname, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "users/%s/products/%s/%s/images/%s"
          .formatted(nickname, slug, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }

  final class ProductCertKeyStrategy implements KeyStrategy {
    private final String slug;
    ProductCertKeyStrategy(String productName) { this.slug = ProductKeyUtil.slug(productName); }
    @Override
    public String keyFor(String nickname, String filename) {
      String ext = KeyStrategy.extOf(filename);
      return "users/%s/products/%s/%s/certs/%s"
          .formatted(nickname, slug, KeyStrategy.ymPath(), KeyStrategy.randName(ext));
    }
  }
}
