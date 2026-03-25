package com.memecommerce.payment.port.usecase.outbox;

import java.util.Collections;
import java.util.List;

public final class PublishPaymentOutboxToQueueCommand {

  private final List<String> outboxIds;

  private PublishPaymentOutboxToQueueCommand(List<String> outboxIds) {
    this.outboxIds = outboxIds == null ? List.of() : List.copyOf(outboxIds);
  }

  public static PublishPaymentOutboxToQueueCommand of(List<String> outboxIds) {
    return new PublishPaymentOutboxToQueueCommand(outboxIds);
  }

  public static PublishPaymentOutboxToQueueCommand empty() {
    return new PublishPaymentOutboxToQueueCommand(Collections.emptyList());
  }

  public List<String> getOutboxIds() {
    return outboxIds;
  }
}
