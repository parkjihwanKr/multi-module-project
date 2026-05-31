package com.memecommerce.product.port.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductTag;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsResponse {

  private final String id;
  private final List<String> productTags;
  private final Instant updatedAt;

  @Builder
  private PatchProductTagsResponse(
      String id,
      List<String> productTags,
      Instant updatedAt) {
    this.id = id;
    this.productTags = productTags == null ? List.of() : List.copyOf(productTags);
    this.updatedAt = updatedAt;
  }

  public static PatchProductTagsResponse from(Product after) {
    if (after == null) {
      return null;
    }
    return PatchProductTagsResponse.builder()
        .id(after.getId())
        .productTags(toTagCodes(after.getTags()))
        .updatedAt(after.getUpdatedAt())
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
