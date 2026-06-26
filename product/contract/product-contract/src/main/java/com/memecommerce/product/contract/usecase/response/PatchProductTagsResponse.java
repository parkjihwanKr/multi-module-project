package com.memecommerce.product.contract.usecase.response;

import java.time.Instant;
import java.util.List;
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

  public static PatchProductTagsResponse of(
      String id, List<String> tags, Instant updatedAt){
    return PatchProductTagsResponse.builder()
        .id(id)
        .productTags(tags)
        .updatedAt(updatedAt)
        .build();
  }
}
