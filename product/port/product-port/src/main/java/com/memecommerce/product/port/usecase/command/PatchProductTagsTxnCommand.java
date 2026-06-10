package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsTxnCommand {
  private final String id;
  private final List<CatalogTag> productTags;
  private final long expectedVer;
  private final String catalogPayloadToJson;

  @Builder
  private PatchProductTagsTxnCommand(
      String id, List<CatalogTag> productTags, long expectedVer, String catalogPayloadToJson) {
    this.id = id;
    this.productTags = productTags;
    this.expectedVer = expectedVer;
    this.catalogPayloadToJson = catalogPayloadToJson;
  }

  public static PatchProductTagsTxnCommand from(
      String id, long expectedVer, PatchProductTagsRequest request, String catalogPayloadToJson){
    return PatchProductTagsTxnCommand.builder()
        .id(id)
        .productTags(request.getProductTags())
        .expectedVer(expectedVer)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}
