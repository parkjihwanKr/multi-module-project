package com.memecommerce.product.port.crud.usecase.command;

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
  private final ProductColor color;
  private final ProductSize size;
  private final List<CatalogTag> tags;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final boolean searchable;
  private final Long searchBoostScore;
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
      ProductColor color,
      ProductSize size,
      List<CatalogTag> tags,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean isCertVisibility,
      boolean searchable,
      Long searchBoostScore,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId, String productEventType, String commerceCatalogOutboxId,
      String commerceCatalogEventType, String commerceCatalogPayloadJson) {
    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.ownerNickname = ownerNickname;
    this.description = description;
    this.quantity = quantity;
    this.price = price;
    this.status = status;
    this.category = category;
    this.color = color;
    this.size = size;
    this.tags = tags;
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    if (coverImageKey == null || coverImageKey.isBlank()
        || thumbnailProductImageKey == null || thumbnailProductImageKey.isBlank()) {
      throw new IllegalArgumentException(
          "coverImageKey and thumbnailProductImageKey are required");
    }
    if (imageKeyList == null || imageKeyList.size() > 10
        || !imageKeyList.contains(coverImageKey)
        || !imageKeyList.contains(thumbnailProductImageKey)) {
      throw new IllegalArgumentException(
          "imageKeyList must contain coverImageKey and thumbnailProductImageKey, up to 10 keys");
    }
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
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
      String color,
      String size,
      List<String> tags,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean certVisibility,
      boolean searchable,
      Long searchBoostScore,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId, String productEventType, String commerceCatalogOutboxId,
      String commerceCatalogEventType, String commerceCatalogPayloadJson) {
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
        .color(ProductColor.from(color))
        .size(ProductSize.from(size))
        .tags(CatalogTag.listOf(tags))
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .isCertVisibility(certVisibility)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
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
