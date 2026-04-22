package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateProductDraftRequest {
  private final String userSub;
  private final String name;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;

  @Builder
  private CreateProductDraftRequest(
      String userSub,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      ProductCategory categories,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images) {
    this.userSub = DomainAssert.requireNonBlank("userSub", userSub);
    this.name = DomainAssert.requireNonBlank("name", name);

    this.quantity = DomainAssert.requireNonNull("quantity", quantity);
    if (this.quantity <= 0) {
      throw new IllegalArgumentException("quantity must be greater than zero");
    }

    this.price = DomainAssert.requireNonNull("price", price);
    if (this.price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("price must be greater than zero");
    }

    this.categories = categories;
    this.description = normalizeBlankToNull(description);
    this.imageKeyList = normalizeList(imageKeyList);
    this.certificateKeyList = normalizeList(certificateKeyList);
    this.images = normalizeList(images);
    this.certificates = normalizeList(certificates);

    boolean hasAnyImages = !this.imageKeyList.isEmpty() || !this.images.isEmpty();
    if (hasAnyImages) {
      this.coverImageKey = DomainAssert.requireNonBlank("coverImageKey", coverImageKey);
      if (!this.imageKeyList.isEmpty() && !this.imageKeyList.contains(this.coverImageKey)) {
        throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
      }
    } else {
      this.coverImageKey = normalizeBlankToNull(coverImageKey);
    }

    assertNoBlankElements("imageKeyList", this.imageKeyList);
    assertNoBlankElements("certificateKeyList", this.certificateKeyList);
  }

  private static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  private static <T> List<T> normalizeList(List<T> values) {
    return values == null ? Collections.emptyList() : values;
  }

  private static void assertNoBlankElements(String fieldName, List<String> list) {
    if (list == null || list.isEmpty()) {
      return;
    }
    for (String value : list) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException(fieldName + " contains blank value");
      }
    }
  }
}
