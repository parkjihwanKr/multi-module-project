package com.memecommerce.order.port.usecase.outbox.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * SQS Consumer 입력을 app 레벨로 전달하기 위한 커맨드.
 * - AWS SQSEvent 같은 런타임 타입을 app이 알지 않도록, body 문자열만 전달한다.
 */
public final class OrderOutboxConsumeCommand {

  private final List<String> bodies;

  private OrderOutboxConsumeCommand(List<String> bodies) {
    // 내부 방어적 복사 + 불변 리스트화
    this.bodies = Collections.unmodifiableList(new ArrayList<>(bodies));
  }

  public static OrderOutboxConsumeCommand of(List<String> bodies) {
    if (bodies == null || bodies.isEmpty()) {
      return new OrderOutboxConsumeCommand(List.of());
    }

    // null/blank 제거(여기서 정책을 통일)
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
