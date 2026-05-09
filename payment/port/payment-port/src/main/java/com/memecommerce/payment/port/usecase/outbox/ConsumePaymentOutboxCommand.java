package com.memecommerce.payment.port.usecase.outbox;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.sqs.event.ConsumePaymentOutboxEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ConsumePaymentOutboxCommand {
  private final List<ConsumePaymentOutboxEvent> events;

  private ConsumePaymentOutboxCommand(List<ConsumePaymentOutboxEvent> events) {
    PaymentAssert.requireNonEmpty("events", events);

    List<ConsumePaymentOutboxEvent> tmp = new ArrayList<>(events.size());
    for (ConsumePaymentOutboxEvent event : events) {
      tmp.add(ValidationAssert.requireNonNull("events", event));
    }
    this.events = Collections.unmodifiableList(tmp);
  }

  public static ConsumePaymentOutboxCommand of(List<ConsumePaymentOutboxEvent> events) {
    return new ConsumePaymentOutboxCommand(events);
  }

  public List<ConsumePaymentOutboxEvent> getEvents() {
    return events;
  }
}
