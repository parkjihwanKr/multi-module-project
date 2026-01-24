package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOutboxCommand {

  private final String outboxId;
  private final String type;
  private final String payloadJson;

  private PrepareOutboxCommand(String outboxId, String type, String payloadJson) {
    DomainAssert.requireNonBlank("outboxId", outboxId);
    DomainAssert.requireNonBlank("type", type);
    DomainAssert.requireNonBlank("payloadJson", payloadJson);
    this.outboxId = outboxId;
    this.type = type;
    this.payloadJson = payloadJson;
  }

  public static PrepareOutboxCommand of(String outboxId, String type, String payloadJson) {
    return PrepareOutboxCommand.builder()
        .outboxId(outboxId)
        .type(type)
        .payloadJson(payloadJson)
        .build();
  }
}
