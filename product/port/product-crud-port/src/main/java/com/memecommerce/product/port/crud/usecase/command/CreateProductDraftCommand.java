package com.memecommerce.product.port.crud.usecase.command;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateProductDraftCommand {
  private final String userSub;
  private final String ownerNickname;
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
  private CreateProductDraftCommand(String userSub, String ownerNickname, String name, String description,
      BigDecimal price, String coverImageKey, List<String> imageKeyList, List<String> certificateKeyList,
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, boolean isCertificateVisible) {
    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
    this.name = name;
    this.price = price;
    if (this.price.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("price는 0보다 커야 합니다.");
    this.description = normalizeBlankToNull(description);
    this.imageKeyList = normalizeList(imageKeyList);
    this.certificateKeyList = normalizeList(certificateKeyList);
    this.images = normalizeList(images);
    this.certificates = normalizeList(certificates);
    if (!this.imageKeyList.isEmpty() || !this.images.isEmpty()) {
      this.coverImageKey = coverImageKey;
      if (!this.imageKeyList.isEmpty() && !this.imageKeyList.contains(this.coverImageKey))
        throw new IllegalArgumentException("coverImageKey는 imageKeyList에 포함되어야 합니다.");
    } else this.coverImageKey = normalizeBlankToNull(coverImageKey);
    assertNoBlankElements("imageKeyList", this.imageKeyList);
    assertNoBlankElements("certificateKeyList", this.certificateKeyList);
    this.isCertificateVisible = isCertificateVisible;
  }

  private static String normalizeBlankToNull(String value) { return value == null || value.isBlank() ? null : value; }
  private static <T> List<T> normalizeList(List<T> value) { return value == null ? Collections.emptyList() : value; }
  private static void assertNoBlankElements(String fieldName, List<String> values) {
    for (String value : values) if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + "에 공란 값이 포함될 수 없습니다.");
  }

  public static CreateProductDraftCommand from(CreateProductDraftRequest request, String ownerNickname) {
    return CreateProductDraftCommand.builder().userSub(request.getUserSub()).ownerNickname(ownerNickname)
        .price(request.getPrice()).coverImageKey(request.getCoverImageKey()).imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList()).certificates(request.getCertificates()).images(request.getImages())
        .isCertificateVisible(request.isCertificateVisible()).name(request.getName()).description(request.getDescription()).build();
  }
}
