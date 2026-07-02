package com.memecommerce.order.port.usecase.outbox.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class OrderOutboxConsumeCommand {

  private final List<String> bodies;

  private OrderOutboxConsumeCommand(List<String> bodies) {
    this.bodies = Collections.unmodifiableList(new ArrayList<>(bodies));
  }

  public static OrderOutboxConsumeCommand of(List<String> bodies) {
    if (bodies == null || bodies.isEmpty()) {
      return new OrderOutboxConsumeCommand(List.of());
    }

    List<String> filtered = new ArrayList<>();
    for (String b : bodies) {
      if (b != null && !b.isBlank()) filtered.add(b);
    }
    return new OrderOutboxConsumeCommand(filtered);
  }

  public List<String> getBodies() {
    return bodies;
  }

  public boolean isEmpty() {
    return bodies.isEmpty();
  }

  @Override
  public String toString() {
    return "OutboxConsumeCommand{bodies=" + bodies.size() + "}";
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof OrderOutboxConsumeCommand)) return false;
    OrderOutboxConsumeCommand that = (OrderOutboxConsumeCommand) o;
    return Objects.equals(bodies, that.bodies);
  }

  @Override
  public int hashCode() {
    return Objects.hash(bodies);
  }
}
