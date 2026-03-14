package com.memecommerce.product.domain.factory;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProductFactory {
  private final Clock clock;

  public ProductFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public Product from(ProductCreateSpec spec) {
    Instant now = Instant.now(clock);

    // Product에는 FileRef/imageList/certificates를 저장하지 않음
    return Product.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(spec.getUserSub())
        .ownerNickname(spec.getOwnerNickname())
        .name(spec.getName())
        .description(spec.getDescription())
        .price(spec.getPrice())
        .status(ProductStatus.REVIEW_PENDING)
        .coverImageKey(spec.getCoverImageKey())
        .imageKeyList(safeList(spec.getImageKeyList()))
        .certificateKeyList(safeList(spec.getCertificateKeyList()))
        .createdAt(now)
        .updatedAt(now)
        .certVisibility(false)
        .build();
  }

  public Product from(String userSub, String ownerNickname, String name,
      String description, BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList) {
    Instant now = Instant.now(clock);

    return Product.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(userSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(description)
        .price(price)
        .status(ProductStatus.REVIEW_PENDING)
        .coverImageKey(coverImageKey)
        .imageKeyList(safeList(imageKeyList))
        .certificateKeyList(safeList(certificateKeyList))
        .createdAt(now)
        .updatedAt(now)
        .certVisibility(false)
        .build();
  }

  public Product update(ProductUpdateSpec u, Product before) {
    final Instant now = Instant.now(clock);

    // 1) 불변 필드 유지
    final String id = before.getId();
    final String userSub = before.getUserSub();

    // 2) 스칼라 필드 병합(null = 미변경)
    final String name = coalesce(u.getName(), before.getName());
    final String description = coalesce(u.getDescription(), before.getDescription());
    final BigDecimal price = coalesce(u.getPrice(), before.getPrice());
    final Boolean certVisibility = coalesce(u.getIsCertVisibility(), before.isCertVisibility());

    // 3) 리스트(S3 key) 병합: null=미변경, 값 있으면 전체 교체
    final List<String> imageKeys =
        (u.getImageKeyList() != null) ? List.copyOf(u.getImageKeyList())
            : before.getImageKeyList();
    final List<String> certKeys =
        (u.getCertificateKeyList() != null) ? List.copyOf(u.getCertificateKeyList())
            : before.getCertificateKeyList();

    // 4) coverImageKey 무결성
    String coverImageKey = u.getCoverImageKey();
    if (coverImageKey == null) {
      // 이미지 리스트가 새로 왔다면 첫 항목 자동, 아니면 기존 유지
      if (u.getImageKeyList() != null) {
        coverImageKey = (imageKeys == null || imageKeys.isEmpty()) ? null : imageKeys.get(0);
      } else {
        coverImageKey = before.getCoverImageKey();
      }
    } else {
      if (imageKeys == null || !imageKeys.contains(coverImageKey)) {
        throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
      }
    }

    // 5) 상태 고정 + 파생키 재계산
    final ProductStatus status = ProductStatus.REVIEW_PENDING;
    final long createdAtMs = before.getCreatedAt().toEpochMilli();
    final String statusCreatedAt = status.getCode() + "#" + createdAtMs;

    // 6) 기본 검증
    validateBasics(name, description);
    validateKeys(imageKeys, certKeys, coverImageKey);

    // 7) 빌드
    return Product.Builder.builder()
        .id(id)
        .userSub(userSub)
        .ownerNickname(before.getOwnerNickname())
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .statusCreatedAt(statusCreatedAt)
        .coverImageKey(coverImageKey)
        .imageKeyList(safeList(imageKeys))
        .certificateKeyList(safeList(certKeys))
        .createdAt(before.getCreatedAt())
        .updatedAt(now)
        .ver(before.getVer())
        .certVisibility(certVisibility)
        .build();
  }

  private static <T> T coalesce(T a, T b) {
    return (a != null) ? a : b;
  }

  private static <T> List<T> safeList(List<T> v) {
    return (v == null) ? List.of() : List.copyOf(v);
  }

  private static void validateBasics(String name, String description) {
    if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
  }

  private static void validateKeys(List<String> imageKeys, List<String> certKeys, String cover) {
    if (cover != null && (imageKeys == null || !imageKeys.contains(cover))) {
      throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
    }
  }
}
