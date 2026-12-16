package com.memecommerce.order.port.burst.prepare;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import java.util.Optional;

public interface BurstPrepareEmojiItemOrderServiceV1 {
  Optional<Order> get(String id);
  Order prepare(PrepareOrderLinesCommand command);
}
