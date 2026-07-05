package com.memecommerce.promotion.port.stream.event.usecase.command;

import com.memecommerce.promotion.port.stream.event.usecase.record.PromotionOutboxStreamRecord;
import java.util.List;

public record PublishPromotionOutboxToQueueCommand(List<PromotionOutboxStreamRecord> records) {

  public static PublishPromotionOutboxToQueueCommand of(List<PromotionOutboxStreamRecord> records) {
    return new PublishPromotionOutboxToQueueCommand(records == null ? List.of() : List.copyOf(records));
  }
}
