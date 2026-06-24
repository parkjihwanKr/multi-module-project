package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateProductDraftCommand {
  // 사용자 정보
  private final String userSub;
  private final String ownerNickname;

  // 상품 정보
  private final String name;
  private final String description;
  private final BigDecimal price;

  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;

  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;

  private final boolean isCertificateVisible;

  @Builder
  private CreateProductDraftCommand(
      String userSub, String ownerNickname, String name, String description,
      BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList,
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, boolean isCertificateVisible) {
    // 1) 필수값(기본)
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.name = ValidationAssert.requireNonBlank("name", name);

    // 2) 가격 정책: 필수 + 양수(0/음수 금지)
    this.price = ValidationAssert.requireNonNull("price", price);
    if (this.price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("price는 0보다 커야 합니다.");
    }

    // 3) 선택값 정규화(빈 값은 null로 통일하는 편이 안전)
    this.description = normalizeBlankToNull(description);

    // 4) 리스트 null-safe 정규화
    this.imageKeyList = normalizeList(imageKeyList);
    this.certificateKeyList = normalizeList(certificateKeyList);
    this.images = normalizeList(images);
    this.certificates = normalizeList(certificates);

    // 5) coverImageKey 규칙:
    // - 이미지가 하나라도 있으면 coverImageKey는 필수(공란 불가)
    // - coverImageKey는 imageKeyList 내에 포함되어야 함
    final boolean hasAnyImages = !this.imageKeyList.isEmpty() || !this.images.isEmpty();
    if (hasAnyImages) {
      this.coverImageKey = ValidationAssert.requireNonBlank("coverImageKey", coverImageKey);
      if (!this.imageKeyList.isEmpty() && !this.imageKeyList.contains(this.coverImageKey))
        throw new IllegalArgumentException("coverImageKey는 imageKeyList에 포함되어야 합니다.");
    } else {
      // 이미지가 없으면 coverImageKey는 null/blank 허용(정규화)
      this.coverImageKey = normalizeBlankToNull(coverImageKey);
    }

    // 6) 리스트 원소 무결성(선택이지만, 런타임 오류 예방)
    assertNoBlankElements("imageKeyList", this.imageKeyList);
    assertNoBlankElements("certificateKeyList", this.certificateKeyList);

    this.isCertificateVisible = isCertificateVisible;
  }

  private static String normalizeBlankToNull(String v) {
    return (v == null || v.isBlank()) ? null : v;
  }

  private static <T> List<T> normalizeList(List<T> v) {
    return v == null ? Collections.emptyList() : v;
  }

  private static void assertNoBlankElements(String fieldName, List<String> list) {
    if (list == null || list.isEmpty()) return;
    for (String s : list) {
      if (s == null || s.isBlank()) {
        throw new IllegalArgumentException(fieldName + "에 공란 값이 포함될 수 없습니다.");
      }
    }
  }

  public static CreateProductDraftCommand from(
      CreateProductDraftRequest request, String ownerNickname) {
    return CreateProductDraftCommand.builder()
        .userSub(request.getUserSub())
        .ownerNickname(ownerNickname)
        .price(request.getPrice())
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .certificates(request.getCertificates())
        .images(request.getImages())
        .isCertificateVisible(false)
        .name(request.getName())
        .description(request.getDescription())
        .build();
  }
}
