package com.memecommerce.product.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsRequest {
  private final String id;
  private final String sub;
  private final String role;
  private final List<CatalogTag> productTags;

  @Builder
  private PatchProductTagsRequest(
      String id, String sub, String role, List<String> productTags) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);
    this.productTags = ValidationAssert.normalizeList(CatalogTag.listOf(productTags));
  }

  public static PatchProductTagsRequest of(
      String id, String sub, String role, List<String> productTags) {
    return PatchProductTagsRequest.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .productTags(productTags)
        .build();
  }
}
