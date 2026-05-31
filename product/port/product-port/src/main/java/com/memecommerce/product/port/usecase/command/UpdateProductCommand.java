package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UpdateProductCommand {
  private final String userSub;
  private final String ownerNickname;
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final Boolean certVisibility;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final List<ProductTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;

  @Builder
  private UpdateProductCommand(
      String userSub,
      String ownerNickname,
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory categories,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      Boolean certVisibility,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<ProductTag> tags,
      boolean searchable,
      Long searchBoostScore) {
    this.userSub = DomainAssert.requireNonBlank("userSub", userSub);
    this.ownerNickname = DomainAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.id = DomainAssert.requireNonBlank("id", id);
    this.name = DomainAssert.requireNonBlank("name", name);
    this.price = DomainAssert.requireNonNull("price", price);
    if (this.price.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("price must be greater than zero");
    }

    this.categories = categories;
    this.description = normalizeBlankToNull(description);
    this.coverImageKey = normalizeBlankToNull(coverImageKey);
    this.imageKeyList = normalizeList(imageKeyList);
    this.certificateKeyList = normalizeList(certificateKeyList);
    this.certVisibility = certVisibility;
    this.certificates = normalizeList(certificates);
    this.images = normalizeList(images);
    this.tags = normalizeList(tags);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;

    validateCoverImageRule();
    assertNoBlankElements("imageKeyList", this.imageKeyList);
    assertNoBlankElements("certificateKeyList", this.certificateKeyList);
  }

  public static UpdateProductCommand of(Product before, PatchProductRequest req, String nickname) {
    if (before == null || req == null) {
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }

    String name = req.getName() == null ? before.getName() : req.getName();
    String description = req.getDescription() == null ? before.getDescription() : req.getDescription();
    BigDecimal price = req.getPrice() == null ? before.getPrice() : req.getPrice();
    ProductCategory categories =
        req.getCategories() == null ? before.getCategories() : req.getCategories();
    List<String> imageKeyList =
        req.getImageKeyList() == null ? before.getImageKeyList() : req.getImageKeyList();
    List<String> certificateKeyList =
        req.getCertificateKeyList() == null ? before.getCertificateKeyList() : req.getCertificateKeyList();
    String coverImageKey =
        req.getCoverImageKey() == null ? before.getCoverImageKey() : req.getCoverImageKey();
    Boolean certVisibility =
        req.getCertVisibility() == null ? before.isCertVisibility() : req.getCertVisibility();
    List<ProductTag> tags = req.getTags() == null ? before.getTags() : req.getTags();
    boolean searchable =
        req.getSearchable() == null ? before.isSearchable() : req.getSearchable();
    Long searchBoostScore =
        req.getSearchBoostScore() == null ? before.getSearchBoostScore() : req.getSearchBoostScore();

    boolean imageFieldsProvided = req.getImageKeyList() != null || req.getImages() != null;
    if (imageFieldsProvided) {
      if (coverImageKey == null || coverImageKey.isBlank()) {
        throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, "coverImageKey");
      }
      if (imageKeyList == null || imageKeyList.isEmpty()) {
        throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, "imageKeyList");
      }
      if (!imageKeyList.contains(coverImageKey)) {
        throw new ProductCustomException(
            ProductExceptionCode.INVALID_ARGUMENT,
            "coverImageKey must be included in imageKeyList");
      }
    }

    return UpdateProductCommand.builder()
        .id(req.getId())
        .userSub(req.getUserSub())
        .ownerNickname(nickname)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certVisibility(certVisibility)
        .certificates(req.getCertificates())
        .images(req.getImages())
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .build();
  }

  private void validateCoverImageRule() {
    boolean hasAnyImages = !imageKeyList.isEmpty() || !images.isEmpty();
    if (!hasAnyImages) {
      return;
    }
    if (coverImageKey == null || coverImageKey.isBlank()) {
      throw new IllegalArgumentException("coverImageKey is required when images exist");
    }
    if (!imageKeyList.isEmpty() && !imageKeyList.contains(coverImageKey)) {
      throw new IllegalArgumentException("coverImageKey must be included in imageKeyList");
    }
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
