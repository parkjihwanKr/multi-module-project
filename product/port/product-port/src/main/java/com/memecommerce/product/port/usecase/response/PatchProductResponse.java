package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchProductResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String categories;
  private final String color;
  private final String size;
  private final String ownerNickname;
  private final Instant createdAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final List<String> productTags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long availableQty;
  private final long totalQty;

  public static PatchProductResponse from(Product updated, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(updated.getId())
        .name(updated.getName())
        .description(updated.getDescription())
        .price(ProductResponseSupport.decimal(updated.getPrice()))
        .categories(updated.getCategory().getCode())
        .color(updated.getColor().getCode())
        .size(updated.getSize().getCode())
        .ownerNickname(updated.getOwnerNickname())
        .createdAt(updated.getCreatedAt())
        .imageKeyList(updated.getImageKeyList())
        .certificatesToString(updated.getCertificateKeyList())
        .imageListToString(updated.getImageKeyList())
        .productTags(toTagCodes(updated.getTags()))
        .searchable(updated.isSearchable())
        .coverImageKey(updated.getCoverImageKey())
        .certVisibility(updated.isCertVisibility())
        .availableQty(availableQty)
        .totalQty(totalQty)
        .build();
  }

  public static PatchProductResponse from(UpdateTxnResult updated, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(updated.getId())
        .name(updated.getName())
        .description(updated.getDescription())
        .price(ProductResponseSupport.decimal(updated.getPrice()))
        .categories(updated.getCategory().getCode())
        .color(updated.getColor().getCode())
        .size(updated.getSize().getCode())
        .ownerNickname(updated.getOwnerNickname())
        .createdAt(updated.getCreatedAt())
        .imageKeyList(updated.getImageKeyList())
        .certificatesToString(updated.getCertificateKeyList())
        .imageListToString(updated.getImageKeyList())
        .productTags(toTagCodes(updated.getTags()))
        .searchable(updated.isSearchable())
        .searchBoostScore(updated.getSearchBoostScore())
        .coverImageKey(updated.getCoverImageKey())
        .certVisibility(updated.isCertVisibility())
        .availableQty(availableQty)
        .totalQty(totalQty)
        .build();
  }

  private static List<String> toTagCodes(List<ProductTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return List.of();
    }
    return tags.stream()
        .filter(Objects::nonNull)
        .map(ProductTag::getCode)
        .toList();
  }
}
