package com.memecommerce.product.port.usecase.response;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductSummaryResponse {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final String ownerNickname;
  private final String createdAt;
  private final List<String> certificateKeyList;
  private final List<String> imageKeyList;
  private final String coverImageKey;
  private final boolean certVisibility;
  private final long viewCount;

  @Builder
  private GetProductSummaryResponse(
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory categories,
      String ownerNickname,
      String createdAt,
      List<String> certificateKeyList,
      List<String> imageKeyList,
      String coverImageKey,
      boolean certVisibility,
      long viewCount) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = price;
    this.categories = categories;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.certificateKeyList = certificateKeyList;
    this.imageKeyList = imageKeyList;
    this.coverImageKey = coverImageKey;
    this.certVisibility = certVisibility;
    this.viewCount = viewCount;
  }

  public static PageResult<GetProductSummaryResponse> listOf(
      List<Product> products, String nextCursor, boolean hasMore) {
    return PageResult.of(
        products.stream().map(GetProductSummaryResponse::from).toList(), nextCursor, hasMore);
  }

  public static GetProductSummaryResponse from(Product product) {
    return GetProductSummaryResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .categories(product.getCategories())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt() == null ? null : product.getCreatedAt().toString())
        .certificateKeyList(product.getCertificateKeyList())
        .imageKeyList(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .viewCount(ProductResponseSupport.defaultViewCount(product.getViewCount()))
        .build();
  }

  public static GetProductSummaryResponse from(GetSummarizedProductResult result) {
    return GetProductSummaryResponse.builder()
        .id(result.getId())
        .name(result.getName())
        .description(result.getDescription())
        .price(result.getPrice())
        .categories(null)
        .ownerNickname(result.getOwnerNickname())
        .createdAt(result.getCreatedAt() == null ? null : result.getCreatedAt().toString())
        .certificateKeyList(result.getCertificatesToString())
        .imageKeyList(result.getImageKeyList())
        .coverImageKey(result.getCoverImageKey())
        .certVisibility(result.isCertVisibility())
        .viewCount(ProductResponseSupport.defaultViewCount(result.getViewCount()))
        .build();
  }

  public static GetProductSummaryResponse from(GetProductSummaryResult result) {
    return GetProductSummaryResponse.builder()
        .id(result.getId())
        .name(result.getName())
        .description(result.getDescription())
        .price(result.getPrice())
        .categories(result.getCategories())
        .ownerNickname(result.getOwnerNickname())
        .createdAt(result.getCreatedAt() == null ? null : result.getCreatedAt().toString())
        .certificateKeyList(result.getCertificateKeyList())
        .imageKeyList(result.getImageKeyList())
        .coverImageKey(result.getCoverImageKey())
        .certVisibility(result.isCertVisibility())
        .viewCount(ProductResponseSupport.defaultViewCount(result.getViewCount()))
        .build();
  }
}
