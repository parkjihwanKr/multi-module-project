package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsCommand {
  private final String id;
  private final List<ProductTag> productTags;

  @Builder
  private PatchProductTagsCommand(
      String id, List<ProductTag> productTags) {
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
