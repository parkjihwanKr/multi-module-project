package com.memecommerce.product.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import java.math.BigDecimal;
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
  private final List<ProductTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;

  @Builder
  private CreateProductDraftRequest(
      String userSub,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String categories,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore) {

    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.price = ValidationAssert.requirePositive("price", price);
    this.categories = ProductCategory.from(categories);

    this.description = ValidationAssert.trimToNull(description);
    this.imageKeyList = ValidationAssert.normalizeList(imageKeyList);
    this.certificateKeyList = ValidationAssert.normalizeList(certificateKeyList);
    this.images = ValidationAssert.normalizeList(images);
    this.certificates = ValidationAssert.normalizeList(certificates);
    this.tags = ValidationAssert.normalizeList(ProductTag.listOf(tags));
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;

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
  }

  public static CreateProductDraftRequest of(
      String userSub,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String categories,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore) {

    return CreateProductDraftRequest.builder()
        .userSub(userSub)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .categories(categories)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certificates(certificates)
        .images(images)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .build();
  }
}
