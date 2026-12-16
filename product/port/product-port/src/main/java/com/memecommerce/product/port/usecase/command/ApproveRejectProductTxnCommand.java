package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.ProductStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductTxnCommand {

  private final String sub;
  private final String id;
  private final String ownerSub;
  private final String productName;
  private final String ownerNickname;
  private final String productOutboxId;
  private final String productEventType;
  private final long expectedVer;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;
  private final ProductStatus nextStatus;

  @Builder
  private ApproveRejectProductTxnCommand(
      String sub,
      String id,
      String ownerSub,
      String productName,
      String ownerNickname,
      String productOutboxId,
      String productEventType,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson,
      ProductStatus nextStatus) {
    this.sub = sub;
    this.id = id;
    this.ownerSub = ownerSub;
    this.productName = productName;
    this.ownerNickname = ownerNickname;
    this.productOutboxId = productOutboxId;
    this.productEventType = productEventType;
    this.expectedVer = expectedVer;
    this.catalogOutboxId = catalogOutboxId;
    this.catalogPayloadToJson = catalogPayloadToJson;
    this.nextStatus = nextStatus;
  }

  public static ApproveRejectProductTxnCommand of(
      String sub,
      String id,
      String ownerSub,
      String productName,
      String ownerNickname,
      String productOutboxId,
      String productEventType,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson,
      ProductStatus nextStatus) {
    return ApproveRejectProductTxnCommand.builder()
        .sub(sub)
        .id(id)
        .ownerSub(ownerSub)
        .productName(productName)
        .ownerNickname(ownerNickname)
        .productOutboxId(productOutboxId)
        .productEventType(productEventType)
        .expectedVer(expectedVer)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .nextStatus(nextStatus)
        .build();
  }
}
