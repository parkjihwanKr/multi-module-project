package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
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
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final Boolean certVisibility;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  private PatchProductRequest(
      String id,
      String userSub,
      String role,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String category,
      String color,
      String size,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      Boolean certVisibility,
      List<String> tags,
      Boolean searchable,
      String saleStartAt,
      String saleEndAt) {

    this.id = ValidationAssert.requireNonBlank("id", id);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.role = ValidationAssert.requireNonBlank("role", role);

    this.name = ValidationAssert.trimToNull(name);
    this.description = ValidationAssert.trimToNull(description);
    this.coverImageKey = ValidationAssert.trimToNull(coverImageKey);

    this.quantity = ValidationAssert.requirePositiveIfPresent("quantity", quantity);
    this.price = ValidationAssert.requirePositiveIfPresent("price", price);

    this.category = ProductCategory.from(category);
    this.color = ProductColor.from(color);
    this.size = ProductSize.from(size);
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.images = images;
    this.certificates = certificates;
    this.certVisibility = certVisibility;
    this.tags = CatalogTag.listOf(tags);
    this.searchable = searchable;

    ValidationAssert.requireNoBlankElements("imageKeyList", this.imageKeyList);
    ValidationAssert.requireNoBlankElements("certificateKeyList", this.certificateKeyList);

    boolean imageFieldsProvided =
        this.coverImageKey != null || this.imageKeyList != null || this.images != null;

    if (imageFieldsProvided
        && this.coverImageKey != null
        && this.imageKeyList != null
        && !this.imageKeyList.isEmpty()) {
      ValidationAssert.requireTrue(
          this.imageKeyList.contains(this.coverImageKey),
          "coverImageKey는 imageKeyList에 포함되어야 합니다.");
    }

    this.saleStartAt = Instant.parse(saleStartAt);
    this.saleEndAt = Instant.parse(saleEndAt);
  }

  public static PatchProductRequest of(
      String id,
      String userSub,
      String role,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String category,
      String color,
      String size,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      Boolean certVisibility,
      List<String> tags,
      Boolean searchable,
      String saleStartAt,
      String saleEndAt) {

    return PatchProductRequest.builder()
        .id(id)
        .userSub(userSub)
        .role(role)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .category(category)
        .color(color)
        .size(size)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certificates(certificates)
        .images(images)
        .certVisibility(certVisibility)
        .tags(tags)
        .searchable(searchable)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }
}
