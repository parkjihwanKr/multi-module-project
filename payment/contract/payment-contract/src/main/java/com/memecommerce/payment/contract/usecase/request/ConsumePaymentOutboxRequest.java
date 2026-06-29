package com.memecommerce.payment.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.contract.event.ConsumePaymentOutboxEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ConsumePaymentOutboxRequest {
  private final List<ConsumePaymentOutboxEvent> events;

  private ConsumePaymentOutboxRequest(List<ConsumePaymentOutboxEvent> events) {
    ValidationAssert.requireNonNull("events", events);

    List<ConsumePaymentOutboxEvent> tmp = new ArrayList<>(events.size());
    for (ConsumePaymentOutboxEvent event : events) {
      tmp.add(ValidationAssert.requireNonNull("events", event));
    }
    this.events = Collections.unmodifiableList(tmp);
  }

  public static ConsumePaymentOutboxRequest of(List<ConsumePaymentOutboxEvent> events) {
    return new ConsumePaymentOutboxRequest(events);
  }

  public List<ConsumePaymentOutboxEvent> getEvents() {
    return events;
  }
}
