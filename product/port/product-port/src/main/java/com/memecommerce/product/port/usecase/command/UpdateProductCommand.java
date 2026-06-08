package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.support.ProductAssert;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import java.math.BigDecimal;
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
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final Boolean certVisibility;
  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final List<CatalogTag> tags;
  private final boolean searchable;

  @Builder
  private UpdateProductCommand(
      String userSub,
      String ownerNickname,
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory category,
      ProductColor color,
      ProductSize size,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      Boolean certVisibility,
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      List<CatalogTag> tags,
      boolean searchable) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.price = ValidationAssert.requireNonNull("price", price);
    ProductAssert.compareToZero(this.price);

    this.category = category;
    this.description = ValidationAssert.normalizeBlankToNull(description);
    this.coverImageKey = ValidationAssert.normalizeBlankToNull(coverImageKey);
    this.imageKeyList = ValidationAssert.normalizeList(imageKeyList);
    this.certificateKeyList = ValidationAssert.normalizeList(certificateKeyList);
    this.certVisibility = certVisibility;
    this.certificates = ValidationAssert.normalizeList(certificates);
    this.images = ValidationAssert.normalizeList(images);
    this.tags = ValidationAssert.normalizeList(tags);
    this.searchable = searchable;

    ProductAssert.validateCoverImageRule(imageKeyList, images, coverImageKey);
    ValidationAssert.assertNoBlankElements("imageKeyList", this.imageKeyList);
    ValidationAssert.assertNoBlankElements("certificateKeyList", this.certificateKeyList);

    this.color = color;
    this.size = size;
  }

  public static UpdateProductCommand of(Product before, PatchProductRequest req, String nickname) {
    return UpdateProductCommand.builder()
        .id(before.getId())
        .userSub(req.getUserSub())
        .ownerNickname(nickname)
        .name(req.getName())
        .description(req.getDescription())
        .price(req.getPrice())
        .category(req.getCategory())
        .color(req.getColor())
        .size(req.getSize())
        .coverImageKey(req.getCoverImageKey())
        .imageKeyList(req.getImageKeyList())
        .certificateKeyList(req.getCertificateKeyList())
        .certVisibility(req.getCertVisibility())
        .certificates(req.getCertificates())
        .images(req.getImages())
        .tags(req.getTags())
        .searchable(req.getSearchable())
        .build();
  }
}
