package com.memecommerce.product.domain.factory;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductStatus;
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
    List<FileRef> refs = spec.getFileRefs() == null ? List.of() : spec.getFileRefs();
    List<Product.FileRef> images = refs.stream()
        .filter(fr -> "product-images".equalsIgnoreCase(fr.getType()))
        .toList();
    List<Product.FileRef> certs = refs.stream()
        .filter(fr -> "product-certificates".equalsIgnoreCase(fr.getType()))
        .toList();

    return Product.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(spec.getUserSub())
        .ownerNickname(spec.getOwnerNickname())
        .name(spec.getName())
        .description(spec.getDescription())
        .price(spec.getPrice())
        .quantity(spec.getQuantity())
        .status(ProductStatus.REVIEW_PENDING)
        .coverImageKey(spec.getCoverImageKey())
        .imageKeyList(spec.getImageKeyList())
        .certificateKeyList(spec.getCertificateKeyList())
        .createdAt(now)
        .updatedAt(now)
        .certVisibility(false)
        .imageList(images)
        .certificates(certs)
        .build();
  }

  public Product update(ProductUpdateSpec u, Product before) {
    final Instant now = Instant.now(clock);

    // 1) 불변 필드 유지 (핸들러에서 검증하더라도 2중 안전망)
    final String id = before.getId();
    final String userSub = before.getUserSub();

    // 2) 스칼라 필드 병합(null = 미변경)
    final String name
        = coalesce(u.getName(), before.getName());
    final String description
        = coalesce(u.getDescription(), before.getDescription());
    final Long price
        = coalesce(u.getPrice(), before.getPrice());
    final Long quantity = coalesce(u.getQuantity(), before.getQuantity());
    final Boolean certVisibility
        = coalesce(u.getIsCertVisibility(), before.isCertVisibility());

    // 3) 리스트(S3 경로) 병합: null=미변경, 값 있으면 그대로 반영 (널 대신 빈 리스트로 정규화)
    final List<String> imageKeys =
        (u.getImageKeyList() != null) ? List.copyOf(u.getImageKeyList())
            : before.getImageKeyList();
    final List<String> certKeys  =
        (u.getCertificateKeyList() != null) ? List.copyOf(u.getCertificateKeyList())
            : before.getCertificateKeyList();

    // 4) FileRef(DDB 참조) 결정
    //    - refs가 오면 그것을 단일 진실 원천(SOT)으로 사용
    //    - refs가 없으면 기존 before 값 유지
    final boolean hasRefs = (u.getFileRefs() != null && !u.getFileRefs().isEmpty());
    final List<Product.FileRef> images =
        hasRefs
            ? u.getFileRefs().stream()
            .filter(fr -> "product-images".equalsIgnoreCase(fr.getType()))
            .toList()
            : before.getImageList();
    final List<Product.FileRef> certs =
        hasRefs
            ? u.getFileRefs().stream()
            .filter(fr -> "product-certificates".equalsIgnoreCase(fr.getType()))
            .toList()
            : before.getCertificates();

    // 5) coverImageKey 무결성
    String coverImageKey = u.getCoverImageKey();
    if (coverImageKey == null) {
      // 리스트가 새로 왔다면 첫 항목 자동, 아니면 기존 유지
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

    // 6) 상태 고정 + 파생키 재계산 (GSI 정렬키: "REVIEW_PENDING#<createdAtEpochMillis>")
    final ProductStatus status = ProductStatus.REVIEW_PENDING;
    final long createdAtMs = before.getCreatedAt().toEpochMilli();
    final String statusCreatedAt = status.getCode() + "#" + createdAtMs;

    // 7) 유효성 (필요 시 세부 규칙 추가)
    validateBasics(name, description, price, quantity);
    validateKeys(imageKeys, certKeys, coverImageKey);

    // 8) 빌드(널 대신 빈 리스트로 정규화)
    return Product.Builder.builder()
        .id(id)
        .userSub(userSub) // 불변
        .name(name)
        .description(description)
        .price(price)
        .quantity(quantity)
        .status(status)
        .statusCreatedAt(statusCreatedAt)
        .coverImageKey(coverImageKey)
        .imageKeyList(safeList(imageKeys))           // S3 경로 목록
        .certificateKeyList(safeList(certKeys))      // S3 경로 목록
        .createdAt(before.getCreatedAt())
        .updatedAt(now)
        .ver(before.getVer())
        .certVisibility(certVisibility)
        .imageList(safeList(images))                 // DDB 참조 목록 (PK/SK)
        .certificates(safeList(certs))               // DDB 참조 목록 (PK/SK)
        .build();
  }

  /* ==== helpers ==== */
  private static <T> T coalesce(T a, T b) {
    return (a != null) ? a : b;
  }
  private static <T> List<T> safeList(List<T> v) {
    return (v == null) ? List.of() : List.copyOf(v);
  }

  /** 필수 규칙/제약을 여기에: 가격/수량 범위, 길이 제한 등 */
  private static void validateBasics(
      String name, String description, Long price, Long quantity) {
    if (name == null || name.isBlank())
      throw new IllegalArgumentException("name is required");
    if (price != null && price < 0)
      throw new IllegalArgumentException("price must be >= 0");
    if (quantity != null && quantity < 0)
      throw new IllegalArgumentException("quantity must be >= 0");
  }

  /** S3 키 포맷/개수/커버 포함성 등 */
  private static void validateKeys(List<String> imageKeys, List<String> certKeys, String cover) {
    // 예: 커버는 imageKeys에 포함
    if (cover != null && (imageKeys == null || !imageKeys.contains(cover))) {
      throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
    }
    // 필요 시 S3 prefix/경로패턴 검증 추가 가능
  }
}
