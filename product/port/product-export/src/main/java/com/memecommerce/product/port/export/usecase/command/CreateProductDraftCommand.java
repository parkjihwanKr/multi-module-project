package com.memecommerce.product.port.export.usecase.command;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductDraftCommand {
  private final String id;
  private final String userSub;
  private final String ownerNickname;
  private final String name;
  private final String description;
  private final Long quantity;
  private final BigDecimal price;
  private final String category;
  private final String color;
  private final String size;
  private final List<String> tags;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean certificateVisible;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final String productOutboxId;
  private final String productEventType;
  private final String commerceCatalogOutboxId;
  private final String commerceCatalogEventType;
  private final String commerceCatalogPayloadJson;

  @Builder
  private CreateProductDraftCommand(String id, String userSub, String ownerNickname, String name,
      String description, Long quantity, BigDecimal price, String category, String color,
      String size,
      List<String> tags, String coverImageKey, String thumbnailProductImageKey,
      List<String> imageKeyList, List<String> certificateKeyList, boolean certificateVisible,
      boolean searchable, Long searchBoostScore, Instant saleStartAt, Instant saleEndAt,
      String productOutboxId, String productEventType, String commerceCatalogOutboxId,
      String commerceCatalogEventType, String commerceCatalogPayloadJson) {
    this.id = id;
    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
    this.name = name;
    this.description = description;
    this.quantity = quantity;
    this.price = price;
    this.category = category;
    this.color = color;
    this.size = size;
    this.tags = tags;
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.certificateVisible = certificateVisible;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.productOutboxId = productOutboxId;
    this.productEventType = productEventType;
    this.commerceCatalogOutboxId = commerceCatalogOutboxId;
    this.commerceCatalogEventType = commerceCatalogEventType;
    this.commerceCatalogPayloadJson = commerceCatalogPayloadJson;
  }

  public static CreateProductDraftCommand of(String id) {
    return CreateProductDraftCommand.builder().id(id).build();
  }
}
