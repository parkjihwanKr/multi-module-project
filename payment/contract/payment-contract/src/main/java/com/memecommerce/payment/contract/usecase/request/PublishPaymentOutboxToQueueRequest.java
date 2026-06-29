package com.memecommerce.payment.contract.usecase.request;

import java.util.Collections;
import java.util.List;

public final class PublishPaymentOutboxToQueueRequest {

  private final List<String> outboxIds;

  private PublishPaymentOutboxToQueueRequest(List<String> outboxIds) {
    this.outboxIds = outboxIds == null ? List.of() : List.copyOf(outboxIds);
  }

  public static PublishPaymentOutboxToQueueRequest of(List<String> outboxIds) {
    return new PublishPaymentOutboxToQueueRequest(outboxIds);
  }

  public static PublishPaymentOutboxToQueueRequest empty() {
    return new PublishPaymentOutboxToQueueRequest(Collections.emptyList());
  }

  public List<String> getOutboxIds() {
    return outboxIds;
  }
}
