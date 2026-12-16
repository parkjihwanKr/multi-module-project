package com.memecommerce.order.port.stream.event.usecase.command;

import com.memecommerce.order.port.stream.event.usecase.record.OrderOutboxStreamRecord;
import java.util.List;

public record PublishOrderOutboxToQueueCommand(List<OrderOutboxStreamRecord> records) {

  public PublishOrderOutboxToQueueCommand {
    records = List.copyOf(java.util.Objects.requireNonNull(records, "records"));
  }

  public static PublishOrderOutboxToQueueCommand of(List<OrderOutboxStreamRecord> records) {
    return new PublishOrderOutboxToQueueCommand(records);
  }
}
