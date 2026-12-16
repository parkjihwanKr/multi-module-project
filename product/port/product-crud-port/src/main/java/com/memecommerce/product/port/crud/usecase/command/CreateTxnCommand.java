package com.memecommerce.product.port.crud.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateTxnCommand {

  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductStatus status;
  private final ProductCategory category;
  private final List<ProductColor> color;
  private final List<ProductSize> size;
  private final List<CatalogTag> tags;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final String productOutboxId;
  private final String productEventType;
  private final String commerceCatalogOutboxId;
  private final String commerceCatalogEventType;
  private final String commerceCatalogPayloadJson;

  @Builder
  private CreateTxnCommand(
      String id,
      String userSub,
      String name,
      String ownerNickname,
      String description,
      Long quantity,
      BigDecimal price,
      ProductStatus status,
      ProductCategory category,
      List<ProductColor> color,
      List<ProductSize> size,
      List<CatalogTag> tags,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean isCertVisibility,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId,
      String productEventType,
      String commerceCatalogOutboxId,
      String commerceCatalogEventType,
      String commerceCatalogPayloadJson) {
    this.id = id;
    this.userSub = userSub;
    ContentTextAssert.requireTitle("이름", name);
    this.name = name;
    this.ownerNickname = ownerNickname;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.quantity = quantity;
    this.price = price;
    this.status = status;
    this.category = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.tags = tags;
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    if (coverImageKey == null
        || coverImageKey.isBlank()
        || thumbnailProductImageKey == null
        || thumbnailProductImageKey.isBlank()) {
      throw new IllegalArgumentException("coverImageKey and thumbnailProductImageKey are required");
    }
    if (imageKeyList == null
        || imageKeyList.size() > 10
        || !imageKeyList.contains(coverImageKey)
        || !imageKeyList.contains(thumbnailProductImageKey)) {
      throw new IllegalArgumentException(
          "imageKeyList must contain coverImageKey and thumbnailProductImageKey, up to 10 keys");
    }
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.productOutboxId = productOutboxId;
    this.productEventType = productEventType;
    this.commerceCatalogOutboxId = commerceCatalogOutboxId;
    this.commerceCatalogEventType = commerceCatalogEventType;
    this.commerceCatalogPayloadJson = commerceCatalogPayloadJson;
  }

  public static CreateTxnCommand of(
      String id,
      String userSub,
      String name,
      String ownerNickname,
      String description,
      Long quantity,
      BigDecimal price,
      ProductStatus status,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean certVisibility,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId,
      String productEventType,
      String commerceCatalogOutboxId,
      String commerceCatalogEventType,
      String commerceCatalogPayloadJson) {
    return CreateTxnCommand.builder()
        .id(id)
        .userSub(userSub)
        .name(name)
        .ownerNickname(ownerNickname)
        .description(description)
        .quantity(quantity)
        .price(price)
        .status(status)
        .category(ProductCategory.from(category))
        .color(ProductColor.fromCodes(color))
        .size(ProductSize.fromCodes(size))
        .tags(CatalogTag.listOf(tags))
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .isCertVisibility(certVisibility)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .productOutboxId(productOutboxId)
        .productEventType(productEventType)
        .commerceCatalogOutboxId(commerceCatalogOutboxId)
        .commerceCatalogEventType(commerceCatalogEventType)
        .commerceCatalogPayloadJson(commerceCatalogPayloadJson)
        .build();
  }
}
