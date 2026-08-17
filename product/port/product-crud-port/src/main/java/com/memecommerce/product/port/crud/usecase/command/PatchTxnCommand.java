package com.memecommerce.product.port.crud.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchTxnCommand {

  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final ProductStatus status;
  private final ProductStatus previousStatus;
  private final Long quantity;
  private final BigDecimal price;
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final String previousNormalizedName;
  private final Instant createdAt;
  private final long expectedVer;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final String productOutboxId;
  private final String productEventType;
  private final String commerceCatalogOutboxId;
  private final String commerceCatalogEventType;
  private final String commerceCatalogPayloadJson;

  @Builder
  private PatchTxnCommand(
      String id,
      String userSub,
      String name,
      String ownerNickname,
      String description,
      ProductStatus status,
      ProductStatus previousStatus,
      Long quantity,
      BigDecimal price,
      ProductCategory category,
      ProductColor color,
      ProductSize size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean isCertVisibility,
      List<CatalogTag> tags,
      boolean searchable,
      String previousNormalizedName,
      Instant createdAt,
      long expectedVer,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId, String productEventType, String commerceCatalogOutboxId,
      String commerceCatalogEventType, String commerceCatalogPayloadJson) {
    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.ownerNickname = ownerNickname;
    this.description = description;
    this.status = status;
    this.previousStatus = previousStatus;
    this.quantity = quantity;
    this.price = price;
    this.category = category;
    this.color = color;
    this.size = size;
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.tags = tags;
    this.searchable = searchable;
    this.previousNormalizedName = previousNormalizedName;
    this.createdAt = createdAt;
    this.expectedVer = expectedVer;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.productOutboxId = productOutboxId;
    this.productEventType = productEventType;
    this.commerceCatalogOutboxId = commerceCatalogOutboxId;
    this.commerceCatalogEventType = commerceCatalogEventType;
    this.commerceCatalogPayloadJson = commerceCatalogPayloadJson;
  }

  public static PatchTxnCommand of(
      String id,
      String userSub,
      String name,
      String ownerNickname,
      String description,
      ProductStatus previousStatus,
      Long quantity,
      BigDecimal price,
      String category,
      String color,
      String size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      Boolean certVisibility,
      List<String> tags,
      Boolean searchable,
      String previousName,
      Instant createdAt,
      long expectedVer,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId,
      String productEventType, ProductStatus targetStatus, String commerceCatalogOutboxId,
      String commerceCatalogEventType, String commerceCatalogPayloadJson) {
    return PatchTxnCommand.builder()
        .id(id)
        .userSub(userSub)
        .name(name)
        .ownerNickname(ownerNickname)
        .description(description)
        .status(targetStatus)
        .previousStatus(previousStatus)
        .quantity(quantity)
        .price(price)
        .category(ProductCategory.from(category))
        .color(ProductColor.from(color))
        .size(ProductSize.from(size))
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .isCertVisibility(Boolean.TRUE.equals(certVisibility))
        .tags(CatalogTag.listOf(tags))
        .searchable(Boolean.TRUE.equals(searchable))
        .previousNormalizedName(normalizeName(previousName))
        .createdAt(createdAt)
        .expectedVer(expectedVer)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .productOutboxId(productOutboxId)
        .productEventType(productEventType)
        .commerceCatalogOutboxId(commerceCatalogOutboxId)
        .commerceCatalogEventType(commerceCatalogEventType)
        .commerceCatalogPayloadJson(commerceCatalogPayloadJson)
        .build();
  }

  private static String normalizeName(String value) {
    if (value == null) {
      return "";
    }
    return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }
}
