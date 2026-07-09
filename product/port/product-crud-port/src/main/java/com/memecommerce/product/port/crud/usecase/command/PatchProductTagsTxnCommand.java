package com.memecommerce.product.port.crud.usecase.command;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductTagsTxnCommand {

  private final String id;
  private final List<CatalogTag> productTags;
  private final long expectedVer;

  @Builder
  private PatchProductTagsTxnCommand(
      String id,
      List<CatalogTag> productTags,
      long expectedVer) {
    this.id = id;
    this.productTags = productTags;
    this.expectedVer = expectedVer;
  }

  public static PatchProductTagsTxnCommand of(
      String id,
      List<String> productTags,
      long expectedVer) {
    return PatchProductTagsTxnCommand.builder()
        .id(id)
        .productTags(CatalogTag.listOf(productTags))
        .expectedVer(expectedVer)
        .build();
  }
}