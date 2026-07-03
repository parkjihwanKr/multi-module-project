package com.memecommerce.order.port.stream.event.usecase.command;

import com.memecommerce.order.port.stream.event.usecase.record.OrderOutboxStreamRecord;
import java.util.List;

public record PublishOrderOutboxToQueueCommand(List<OrderOutboxStreamRecord> records) {

  public static PublishOrderOutboxToQueueCommand of(List<OrderOutboxStreamRecord> records) {
    return new PublishOrderOutboxToQueueCommand(records == null ? List.of() : List.copyOf(records));
  }
}
