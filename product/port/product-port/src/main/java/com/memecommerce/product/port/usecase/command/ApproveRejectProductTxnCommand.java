package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductTxnCommand {

  private final String sub;
  private final String id;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;
  private final long expectedVer;

  @Builder
  private ApproveRejectProductTxnCommand(
      String sub,
      String id,
      String catalogOutboxId,
      String catalogPayloadToJson,
      long expectedVer) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.catalogOutboxId =
        ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson
        = ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
    this.expectedVer = expectedVer;
  }

  public static ApproveRejectProductTxnCommand of(
      String sub, String id, String catalogOutboxId, String catalogPayloadToJson) {
    return ApproveRejectProductTxnCommand.builder()
        .sub(sub)
        .id(id)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .expectedVer(builder().expectedVer)
        .build();
  }
}
