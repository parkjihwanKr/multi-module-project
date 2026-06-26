package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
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
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final String catalogOutboxId;
  private final String catalogPayload;

  @Builder
  private CreateTxnCommand(String id, String userSub, String name, String ownerNickname,
      String description, Long quantity, BigDecimal price, ProductStatus status,
      ProductCategory category, ProductColor color, ProductSize size, List<CatalogTag> tags,
      String coverImageKey, List<String> imageKeyList, List<String> certificateKeyList,
      boolean isCertVisibility, boolean searchable, Long searchBoostScore, Instant createdAt,
      Instant updatedAt, Instant saleStartAt, Instant saleEndAt, String catalogOutboxId,
      String catalogPayload) {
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
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.catalogOutboxId = catalogOutboxId;
    this.catalogPayload = catalogPayload;
  }

  public static CreateTxnCommand from(
      CreateProductDraftRequest request, String id, String nickname,
      ProductStatus status, long searchBoostScore, Instant now,
      String catalogOutboxId, String catalogPayloadJson) {
    return CreateTxnCommand.builder()
        .id(id)
        .userSub(request.getUserSub())
        .name(request.getName())
        .ownerNickname(nickname)
        .description(request.getDescription())
        .quantity(request.getQuantity())
        .price(request.getPrice())
        .status(status)
        .category(ProductCategory.from(request.getCategory()))
        .color(ProductColor.from(request.getColor()))
        .size(ProductSize.from(request.getSize()))
        .tags(CatalogTag.listOf(request.getTags()))
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .isCertVisibility(false)
        .searchable(request.isSearchable())
        .searchBoostScore(searchBoostScore)
        .catalogPayload(catalogPayloadJson)
        .createdAt(now)
        .updatedAt(now)
        .saleStartAt(request.getSaleStartAt())
        .saleEndAt(request.getSaleEndAt())
        .catalogOutboxId(catalogOutboxId)
        .build();
  }
}
