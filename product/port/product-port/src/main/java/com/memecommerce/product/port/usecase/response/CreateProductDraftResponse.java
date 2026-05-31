package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateProductDraftResponse {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory categories;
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
  private final long reservedQty;
  private final long totalQty;
  private final String message;

  public static CreateProductDraftResponse from(
      Product product, Long availQty, Long reservedQty, Long totalQty) {
    return CreateProductDraftResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .categories(product.getCategories())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .certificatesToString(product.getCertificateKeyList())
        .imageListToString(product.getImageKeyList())
        .productTags(toTagCodes(product.getTags()))
        .searchable(product.isSearchable())
        .searchBoostScore(product.getSearchBoostScore())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .availableQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .message("?곹뭹 珥덉븞 寃???? ?곹뭹???깅줉?⑸땲??")
        .build();
  }

  public static CreateProductDraftResponse from(CreateTxnResult result) {
    return CreateProductDraftResponse.builder()
        .id(result.getId())
        .name(result.getName())
        .description(result.getDescription())
        .price(result.getPrice())
        .categories(result.getCategories())
        .ownerNickname(result.getOwnerNickname())
        .createdAt(result.getCreatedAt())
        .imageKeyList(result.getImageKeyList())
        .certificatesToString(result.getCertificateKeyList())
        .imageListToString(result.getImageKeyList())
        .productTags(toTagCodes(result.getTags()))
        .searchable(result.isSearchable())
        .searchBoostScore(result.getSearchBoostScore())
        .coverImageKey(result.getCoverImageKey())
        .certVisibility(result.isCertVisibility())
        .availableQty(result.getAvailQty())
        .reservedQty(result.getReservedQty())
        .totalQty(result.getTotalQty())
        .message("?곹뭹 珥덉븞 寃???? ?곹뭹???깅줉?⑸땲??")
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
