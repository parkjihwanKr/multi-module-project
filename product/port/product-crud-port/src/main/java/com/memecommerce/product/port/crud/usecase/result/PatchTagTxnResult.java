package com.memecommerce.product.port.crud.usecase.result;

import com.memecommerce.common.domain.catalog.CatalogTag;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchTagTxnResult {
  private final String id;
  private final List<CatalogTag> tags;
  private final Instant updatedAt;

  @Builder
  private PatchTagTxnResult(String id, List<CatalogTag> tags, Instant updatedAt) {
    this.id = id;
    this.tags = tags;
    this.updatedAt = updatedAt;
  }

  public static PatchTagTxnResult of(String id, List<CatalogTag> tags, Instant updatedAt) {
    return PatchTagTxnResult.builder()
        .id(id)
        .tags(tags)
        .updatedAt(updatedAt)
        .build();
  }
}
