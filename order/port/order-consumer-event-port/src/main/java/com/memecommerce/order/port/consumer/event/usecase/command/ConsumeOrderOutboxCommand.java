package com.memecommerce.order.port.consumer.event.usecase.command;

import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import java.util.List;

public record ConsumeOrderOutboxCommand(List<OrderOutboxConsumeCommandMessage> messages) {
  public ConsumeOrderOutboxCommand {
    messages = List.copyOf(java.util.Objects.requireNonNull(messages, "messages"));
  }

  public static ConsumeOrderOutboxCommand of(List<OrderOutboxConsumeCommandMessage> messages) {
    return new ConsumeOrderOutboxCommand(messages);
  }
}
