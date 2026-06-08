package com.memecommerce.product.port.usecase.result;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetSummarizedProductResult {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private String ownerNickname;
  private Instant createdAt;
  private List<String> certificatesToString;
  private List<String> imageListToString;
  private String coverImageKey;
  private List<String> imageKeyList;
  private Long viewCount;
  // Not Null

  private boolean certVisibility;

  public static PageResult<GetSummarizedProductResult> listOf(
      List<Product> productItems, String nextCursor, boolean hasMore){
    return PageResult.of(
        productItems.stream().map(GetSummarizedProductResult::of).toList(), nextCursor, hasMore);
  }

  public static GetSummarizedProductResult of(Product product) {
    return GetSummarizedProductResult.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .certificatesToString(product.getCertificateKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .viewCount(product.getViewCount())
        .build();
  }
}
