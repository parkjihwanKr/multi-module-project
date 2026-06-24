package com.memecommerce.product.app.composer;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProductCatalogOutboxDraft {
  private final String outboxId;
  private final String payloadJson;

  @Builder
  private ProductCatalogOutboxDraft(String outboxId, String payloadJson) {
    if (outboxId == null || outboxId.isBlank())
      throw new IllegalArgumentException("catalogOutboxId는 필수입니다.");
    if (payloadJson == null || payloadJson.isBlank())
      throw new IllegalArgumentException("catalogPayloadJson은 필수입니다.");
    this.outboxId = outboxId;
    this.payloadJson = payloadJson;
  }

  public static ProductCatalogOutboxDraft of(String outboxId, String payloadJson) {
    return ProductCatalogOutboxDraft.builder()
        .outboxId(outboxId)
        .payloadJson(payloadJson)
        .build();
  }
}
