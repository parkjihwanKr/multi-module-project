package com.memecommerce.order.port.usecase.outbox.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * SQS Consumer ?낅젰??app ?덈꺼濡??꾨떖?섍린 ?꾪븳 而ㅻ㎤??
 * - AWS SQSEvent 媛숈? ?고?????낆쓣 app???뚯? ?딅룄濡? body 臾몄옄?대쭔 ?꾨떖?쒕떎.
 */
public final class OrderOutboxConsumeCommand {

  private final List<String> bodies;

  private OrderOutboxConsumeCommand(List<String> bodies) {
    // ?대? 諛⑹뼱??蹂듭궗 + 遺덈? 由ъ뒪?명솕
    this.bodies = Collections.unmodifiableList(new ArrayList<>(bodies));
  }

  public static OrderOutboxConsumeCommand of(List<String> bodies) {
    if (bodies == null || bodies.isEmpty()) {
      return new OrderOutboxConsumeCommand(List.of());
    }

    // null/blank ?쒓굅(?ш린???뺤콉???듭씪)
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
