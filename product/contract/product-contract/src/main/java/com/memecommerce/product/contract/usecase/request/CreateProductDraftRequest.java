package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import java.math.BigDecimal;
import java.time.Instant;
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
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final List<CatalogTag> tags;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final boolean searchable;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  private CreateProductDraftRequest(
      String userSub, String name, String description, Long quantity, BigDecimal price,
      String category, String color, String size, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList, List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images, List<String> tags, boolean searchable,
      String saleStartAt, String saleEndAt) {

    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.price = ValidationAssert.requirePositive("price", price);
    this.category = ProductCategory.from(category);

    this.description = ValidationAssert.trimToNull(description);
    this.imageKeyList = ValidationAssert.normalizeList(imageKeyList);
    this.certificateKeyList = ValidationAssert.normalizeList(certificateKeyList);
    this.images = ValidationAssert.normalizeList(images);
    this.certificates = ValidationAssert.normalizeList(certificates);
    this.tags = ValidationAssert.normalizeList(CatalogTag.listOf(tags));
    this.searchable = searchable;

    boolean hasAnyImages = !this.imageKeyList.isEmpty() || !this.images.isEmpty();
    if (hasAnyImages) {
      this.coverImageKey = ValidationAssert.requireNonBlank("coverImageKey", coverImageKey);

      ValidationAssert.requireTrue(
          this.imageKeyList.isEmpty() || this.imageKeyList.contains(this.coverImageKey),
          "coverImageKey는 imageKeyList에 포함되어야 합니다.");
    } else {
      this.coverImageKey = ValidationAssert.trimToNull(coverImageKey);
    }

    ValidationAssert.requireNoBlankElements("imageKeyList", this.imageKeyList);
    ValidationAssert.requireNoBlankElements("certificateKeyList", this.certificateKeyList);

    this.color = ProductColor.from(color);
    this.size = ProductSize.from(size);
    this.saleStartAt = Instant.parse(saleStartAt);
    this.saleEndAt = Instant.parse(saleEndAt);
  }

  public static CreateProductDraftRequest of(
      String userSub, String name, String description, Long quantity, BigDecimal price,
      String category, String color, String size, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList, List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images, List<String> tags, boolean searchable,
      String saleStartAt, String saleEndAt) {

    return CreateProductDraftRequest.builder()
        .userSub(userSub)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .category(category)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certificates(certificates)
        .images(images)
        .tags(tags)
        .searchable(searchable)
        .color(color)
        .size(size)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }
}
