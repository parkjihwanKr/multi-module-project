package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductRequest {
  private final String id;
  private final String userSub;
  private final String role;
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
  private final Boolean certVisibility;

  @Builder
  private PatchProductRequest(
      String id,
      String userSub,
      String role,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      ProductCategory categories,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      Boolean certVisibility) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.role = ValidationAssert.requireNonBlank("role", role);
    this.name = normalizeBlankToNull(name);
    this.description = normalizeBlankToNull(description);
    this.coverImageKey = normalizeBlankToNull(coverImageKey);

    if (quantity != null && quantity <= 0) {
      throw new IllegalArgumentException("quantity must be greater than zero");
    }
    this.quantity = quantity;

    if (price != null && price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("price must be greater than zero");
    }
    this.price = price;
    this.categories = categories;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.images = images;
    this.certificates = certificates;
    this.certVisibility = certVisibility;

    if (this.imageKeyList != null) {
      assertNoBlankElements("imageKeyList", this.imageKeyList);
    }
    if (this.certificateKeyList != null) {
      assertNoBlankElements("certificateKeyList", this.certificateKeyList);
    }

    boolean imageFieldsProvided =
        this.coverImageKey != null || this.imageKeyList != null || this.images != null;
    if (imageFieldsProvided
        && this.coverImageKey != null
        && this.imageKeyList != null
        && !this.imageKeyList.isEmpty()
        && !this.imageKeyList.contains(this.coverImageKey)) {
      throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
    }
  }

  private static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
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
