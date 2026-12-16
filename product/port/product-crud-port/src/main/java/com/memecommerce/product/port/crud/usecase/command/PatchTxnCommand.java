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
  private final List<ProductColor> color;
  private final List<ProductSize> size;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final List<CatalogTag> tags;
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
      List<ProductColor> color,
      List<ProductSize> size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean isCertVisibility,
      List<CatalogTag> tags,
      String previousNormalizedName,
      Instant createdAt,
      long expectedVer,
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
    this.status = status;
    this.previousStatus = previousStatus;
    this.quantity = quantity;
    this.price = price;
    this.category = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.tags = tags;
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
      List<String> color,
      List<String> size,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      Boolean certVisibility,
      List<String> tags,
      String previousName,
      Instant createdAt,
      long expectedVer,
      Instant saleStartAt,
      Instant saleEndAt,
      String productOutboxId,
      String productEventType,
      ProductStatus targetStatus,
      String commerceCatalogOutboxId,
      String commerceCatalogEventType,
      String commerceCatalogPayloadJson) {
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
        .color(ProductColor.fromCodes(color))
        .size(ProductSize.fromCodes(size))
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .isCertVisibility(Boolean.TRUE.equals(certVisibility))
        .tags(CatalogTag.listOf(tags))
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
