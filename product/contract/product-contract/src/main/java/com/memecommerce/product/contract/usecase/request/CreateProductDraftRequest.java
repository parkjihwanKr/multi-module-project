package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.policy.ProductOptionPolicy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateProductDraftRequest {
  private final String productId;
  private final String userSub;
  private final String name;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> tags;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final List<ImageDimension> imageDimensions;
  private final boolean isCertificateVisible;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  private CreateProductDraftRequest(
      String productId,
      String userSub,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String category,
      List<String> color,
      List<String> size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<ImageDimension> imageDimensions,
      List<String> tags,
      boolean isCertificateVisible,
      String saleStartAt,
      String saleEndAt) {

    this.productId = validateProductId(productId);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.price = ValidationAssert.requirePositive("price", price);
    this.category = ProductCategory.from(category == null ? "ETC" : category).getCode();

    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.trimToNull(description);
    this.imageKeyList = ValidationAssert.normalizeList(imageKeyList);
    this.certificateKeyList = ValidationAssert.normalizeList(certificateKeyList);
    this.images = ValidationAssert.normalizeList(images);
    this.imageDimensions = ValidationAssert.normalizeList(imageDimensions);
    this.certificates = ValidationAssert.normalizeList(certificates);
    this.tags = ValidationAssert.normalizeList(tags);
    this.isCertificateVisible = isCertificateVisible;

    String requiredCoverImageKey = ValidationAssert.requireNonBlank("coverImageKey", coverImageKey);
    boolean hasAnyImages = !this.imageKeyList.isEmpty() || !this.images.isEmpty();
    if (hasAnyImages) {
      this.coverImageKey = requiredCoverImageKey;

      ValidationAssert.requireTrue(
          this.imageKeyList.contains(this.coverImageKey),
          "coverImageKey는 imageKeyList에 포함되어야 합니다.");
    } else {
      this.coverImageKey = requiredCoverImageKey;
    }

    this.thumbnailProductImageKey =
        ValidationAssert.requireNonBlank("thumbnailProductImageKey", thumbnailProductImageKey);
    ValidationAssert.requireTrue(
        this.imageKeyList.contains(this.thumbnailProductImageKey),
        "thumbnailProductImageKey must be contained in imageKeyList");
    ValidationAssert.requireTrue(
        this.imageKeyList.size() <= 10, "imageKeyList must contain at most 10 image keys");
    ValidationAssert.requireTrue(
        this.images.size() <= 10, "images must contain at most 10 product images");
    ValidationAssert.requireTrue(
        this.imageDimensions.size() == this.imageKeyList.size(),
        "imageDimensions must be provided for every image key");
    ValidationAssert.requireTrue(
        this.imageDimensions.stream().allMatch(ImageDimension::isStandardSquare),
        "상품 이미지는 한 변이 10px 단위인 정사각형이어야 합니다.");
    ValidationAssert.requireTrue(
        this.imageDimensions.stream()
            .map(ImageDimension::key)
            .toList()
            .containsAll(this.imageKeyList),
        "imageDimensions must match imageKeyList");

    ValidationAssert.requireNoBlankElements("imageKeyList", this.imageKeyList);
    ValidationAssert.requireNoBlankElements("certificateKeyList", this.certificateKeyList);

    var options = ProductOptionPolicy.forCategory(ProductCategory.from(this.category)).normalize(color, size);
    this.color = options.colors();
    this.size = options.sizes();
    this.saleStartAt = Instant.parse(ValidationAssert.requireNonBlank("saleStartAt", saleStartAt));
    this.saleEndAt = Instant.parse(ValidationAssert.requireNonBlank("saleEndAt", saleEndAt));
  }

  public static CreateProductDraftRequest of(
      String productId,
      String userSub,
      String name,
      String description,
      Long quantity,
      BigDecimal price,
      String category,
      List<String> color,
      List<String> size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<ImageDimension> imageDimensions,
      List<String> tags,
      boolean isCertificateVisible,
      String saleStartAt,
      String saleEndAt) {

    return CreateProductDraftRequest.builder()
        .productId(productId)
        .userSub(userSub)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .category(category)
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certificates(certificates)
        .images(images)
        .imageDimensions(imageDimensions)
        .tags(tags)
        .isCertificateVisible(isCertificateVisible)
        .color(color)
        .size(size)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }

  private static String validateProductId(String productId) {
    String normalized = ValidationAssert.trimToNull(productId);
    if (normalized == null) {
      return null;
    }
    try {
      return UUID.fromString(normalized).toString();
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("productId must be a UUID", exception);
    }
  }

  public record ImageDimension(String key, Long width, Long height) {
    public ImageDimension {
      key = ValidationAssert.requireNonBlank("imageDimensions.key", key);
      width = ValidationAssert.requirePositive("imageDimensions.width", width);
      height = ValidationAssert.requirePositive("imageDimensions.height", height);
    }

    public boolean isStandardSquare() {
      return width.equals(height) && width % 10 == 0;
    }
  }
}
