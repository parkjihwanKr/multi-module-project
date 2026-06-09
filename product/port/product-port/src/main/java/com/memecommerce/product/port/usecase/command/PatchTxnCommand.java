package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class PatchTxnCommand {
  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final String status;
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
  private final String catalogPayloadToJson;

  public static PatchTxnCommand from(
      Product before, PatchProductRequest request, String catalogPayloadToJson) {
    return PatchTxnCommand.builder()
        .id(request.getId())
        .userSub(request.getUserSub())
        .name(request.getName())
        .ownerNickname(before.getOwnerNickname())
        .description(request.getDescription())
        .status(ProductStatus.REVIEW_PENDING.getCode())
        .quantity(request.getQuantity())
        .price(request.getPrice())
        .category(request.getCategory())
        .color(request.getColor())
        .size(request.getSize())
        .coverImageKey(request.getCoverImageKey())
        .imageKeyList(request.getImageKeyList())
        .certificateKeyList(request.getCertificateKeyList())
        .isCertVisibility(Boolean.TRUE.equals(request.getCertVisibility()))
        .tags(request.getTags())
        .searchable(request.isSearchable())
        .previousNormalizedName(normalizeName(before.getName()))
        .createdAt(before.getCreatedAt())
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }

  private static String normalizeName(String value) {
    if (value == null) {
      return "";
    }
    return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }
}
