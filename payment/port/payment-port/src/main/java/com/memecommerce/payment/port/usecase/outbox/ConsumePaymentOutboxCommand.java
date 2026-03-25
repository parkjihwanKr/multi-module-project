package com.memecommerce.payment.port.usecase.outbox;

import com.memecommerce.payment.port.usecase.sqs.event.ConsumePaymentOutboxEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ConsumePaymentOutboxCommand {
  private final List<ConsumePaymentOutboxEvent> events;

  private ConsumePaymentOutboxCommand(List<ConsumePaymentOutboxEvent> events) {
    Objects.requireNonNull(events, "events is required");
    if (events.isEmpty()) throw new IllegalArgumentException("events must not be empty");

    // null 방지 + 불변화
    List<ConsumePaymentOutboxEvent> tmp = new ArrayList<>(events.size());
    for (ConsumePaymentOutboxEvent e : events) {
      tmp.add(Objects.requireNonNull(e, "event is required"));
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
