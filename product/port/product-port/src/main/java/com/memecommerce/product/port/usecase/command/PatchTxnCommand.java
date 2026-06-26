package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.domain.entity.Product;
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
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final String previousNormalizedName;
  private final Instant createdAt;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;
  private final long expectedVer;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  @Builder
  private PatchTxnCommand(String id, String userSub, String name, String ownerNickname,
      String description, ProductStatus status, Long quantity, BigDecimal price,
      ProductCategory category, ProductColor color, ProductSize size, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList, boolean isCertVisibility,
      List<CatalogTag> tags, boolean searchable, String previousNormalizedName, Instant createdAt,
      String catalogOutboxId, String catalogPayloadToJson, long expectedVer,
      Instant saleStartAt, Instant saleEndAt, ProductStatus previousStatus) {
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
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.isCertVisibility = isCertVisibility;
    this.tags = tags;
    this.searchable = searchable;
    this.previousNormalizedName = previousNormalizedName;
    this.createdAt = createdAt;
    this.catalogOutboxId =
        ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson
        = ValidationAssert.requireNonNull("catalogPayloadToJson", catalogPayloadToJson);
    this.expectedVer = ValidationAssert.requireNonNegative("expectedVer", expectedVer);
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
  }

  public static PatchTxnCommand from(
      Product before,
      PatchProductRequest request,
      String catalogOutboxId,
      String catalogPayloadToJson,
      long expectedVer) {
    return PatchTxnCommand.builder()
        .id(request.getId())
        .userSub(request.getUserSub())
        .name(request.getName())
        .ownerNickname(before.getOwnerNickname())
        .description(request.getDescription())
        .status(ProductStatus.REVIEW_PENDING)
        .previousStatus(before.getStatus())
        .quantity(request.getQuantity())
        .price(request.getPrice())
        .category(ProductCategory.from(request.getCategory()))
        .color(ProductColor.from(request.getColor()))
        .size(ProductSize.from(request.getSize()))
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .isCertVisibility(Boolean.TRUE.equals(request.getCertVisibility()))
        .tags(CatalogTag.listOf(request.getTags()))
        .searchable(request.isSearchable())
        .previousNormalizedName(normalizeName(before.getName()))
        .createdAt(before.getCreatedAt())
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .expectedVer(expectedVer)
        .createdAt(before.getCreatedAt())
        .saleStartAt(request.getSaleStartAt())
        .saleEndAt(request.getSaleEndAt())
        .build();
  }

  private static String normalizeName(String value) {
    if (value == null) {
      return "";
    }
    return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }
}
