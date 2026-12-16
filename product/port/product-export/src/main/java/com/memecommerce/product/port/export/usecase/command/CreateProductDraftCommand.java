package com.memecommerce.product.port.export.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductDraftCommand {
  private final String id;
  private final String sourceOutboxId;
  private final String userSub;
  private final String ownerNickname;
  private final String name;
  private final String description;
  private final Long quantity;
  private final List<ProductVariantStockCommand> variants;
  private final BigDecimal price;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> tags;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean certificateVisible;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final String commerceCatalogOutboxId;
  private final String commerceCatalogEventType;
  private final String commerceCatalogPayloadJson;

  @Builder(toBuilder = true)
  private CreateProductDraftCommand(
      String id,
      String sourceOutboxId,
      String userSub,
      String ownerNickname,
      String name,
      String description,
      List<ProductVariantStockCommand> variants,
      Long quantity,
      BigDecimal price,
      String category,
      List<String> color,
      List<String> size,
      List<String> tags,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      boolean certificateVisible,
      Instant saleStartAt,
      Instant saleEndAt,
      String commerceCatalogOutboxId,
      String commerceCatalogEventType,
      String commerceCatalogPayloadJson) {
    this.id = id;
    this.sourceOutboxId = sourceOutboxId;
    this.userSub = userSub;
    this.ownerNickname = ownerNickname;
    ContentTextAssert.requireTitle("이름", name);
    this.name = name;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    var options = ProductOptionSelection.of(category, color, size);
    color = options.getColors();
    size = options.getSizes();
    this.variants =
        variants == null
            ? (color != null
                    && color.size() == 1
                    && size != null
                    && size.size() == 1
                    && quantity != null
                ? List.of(new ProductVariantStockCommand(color.get(0), size.get(0), quantity))
                : List.of())
            : List.copyOf(variants);
    this.quantity = quantity;
    this.price = price;
    this.category = options.getCategory();
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    ValidationAssert.requireNoBlankElements("color", this.color);
    ValidationAssert.requireNoBlankElements("size", this.size);
    this.tags = tags;
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.certificateVisible = certificateVisible;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.commerceCatalogOutboxId = commerceCatalogOutboxId;
    this.commerceCatalogEventType = commerceCatalogEventType;
    this.commerceCatalogPayloadJson = commerceCatalogPayloadJson;
  }
}
