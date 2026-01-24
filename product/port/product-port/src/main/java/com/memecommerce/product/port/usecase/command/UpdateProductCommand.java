package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.FileMeta;
import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateProductCommand {
  private final String id;
  private final String userSub;
  private final String name;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;

  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;

  private final List<FileMeta> certificates;
  private final List<FileMeta> images;

  public UpdateProductCommand(
      String id, String userSub, String name, String description,
      Long quantity, BigDecimal price, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList,
      List<FileMeta> certificates, List<FileMeta> images) {
    // 1) 필수값(기본)
    this.id = DomainAssert.requireNonBlank("id", id);
    this.userSub = DomainAssert.requireNonBlank("userSub", userSub);
    this.name = DomainAssert.requireNonBlank("name", name);

    // 2) 수량 정책: 필수 + 양수 + 최대 2000
    this.quantity = DomainAssert.requireNonNull("quantity", quantity);
    if (this.quantity <= 0)
      throw new IllegalArgumentException("quantity는 1 이상이어야 합니다.");

    // 3) 가격 정책: 필수 + 양수(0/음수 금지)
    this.price = DomainAssert.requireNonNull("price", price);
    if (this.price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("price는 0보다 커야 합니다.");
    }

    // 4) 선택값 정규화(빈 값은 null로 통일하는 편이 안전)
    this.description = normalizeBlankToNull(description);

    // 5) 리스트 null-safe 정규화
    this.imageKeyList = normalizeList(imageKeyList);
    this.certificateKeyList = normalizeList(certificateKeyList);
    this.images = normalizeList(images);
    this.certificates = normalizeList(certificates);

    // 6) coverImageKey 규칙:
    // - 이미지가 하나라도 있으면 coverImageKey는 필수(공란 불가)
    // - coverImageKey는 imageKeyList 내에 포함되어야 함
    final boolean hasAnyImages = !this.imageKeyList.isEmpty() || !this.images.isEmpty();
    if (hasAnyImages) {
      this.coverImageKey = DomainAssert.requireNonBlank("coverImageKey", coverImageKey);
      if (!this.imageKeyList.isEmpty() && !this.imageKeyList.contains(this.coverImageKey))
        throw new IllegalArgumentException("coverImageKey는 imageKeyList에 포함되어야 합니다.");
    } else {
      // 이미지가 없으면 coverImageKey는 null/blank 허용(정규화)
      this.coverImageKey = normalizeBlankToNull(coverImageKey);
    }

    // 7) 리스트 원소 무결성(선택이지만, 런타임 오류 예방)
    assertNoBlankElements("imageKeyList", this.imageKeyList);
    assertNoBlankElements("certificateKeyList", this.certificateKeyList);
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

  public static UpdateTxnCommand toTxnCommand(
      UpdateProductCommand command, Product before, String nickname) {

    // prev normalized name (유니크 갱신용)
    String prevNorm = normalizeName(before.getName());

    // certVisibility: command에 값이 없으면 before 유지(※ 지금 command에 필드가 없으니 before 유지)
    boolean certVisibility = before.isCertVisibility();

    // status도 command에서 안 바꾸면 before 유지
    String status = before.getStatus().getCode();

    return UpdateTxnCommand.builder()
        .id(command.getId())
        .userSub(command.getUserSub())
        .name(command.getName())
        .ownerNickname(nickname)
        .description(command.getDescription())
        .quantity(command.getQuantity())
        .price(command.getPrice())
        .coverImageKey(command.getCoverImageKey())
        .imageKeyList(command.getImageKeyList())
        .certificateKeyList(command.getCertificateKeyList())
        .isCertVisibility(certVisibility)
        .status(status)
        .previousNormalizedName(prevNorm)
        .build();
  }

  private static String normalizeName(String name) {
    if (name == null) return "";
    return name.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
  }

}
