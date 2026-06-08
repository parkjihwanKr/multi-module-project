package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsCommand {
  private final String id;
  private final List<CatalogTag> productTags;

  @Builder
  private PatchProductTagsCommand(
      String id, List<CatalogTag> productTags) {
    this.id = id;
    this.productTags = productTags;
  }

  public static PatchProductTagsCommand from(
      String id, PatchProductTagsRequest request){
    return PatchProductTagsCommand.builder()
        .id(id)
        .productTags(request.getProductTags())
        .build();
  }
}
