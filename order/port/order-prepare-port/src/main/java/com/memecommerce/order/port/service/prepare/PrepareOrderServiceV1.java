package com.memecommerce.order.port.service.prepare;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.util.Optional;

public interface PrepareOrderServiceV1 {
  Order prepare(DraftPrepareCommand cmd);
  Order prepareLines(PrepareOrderLinesCommand command);
  Optional<Order> getPreparedOrder(String orderId);
  Optional<Order> findPendingOrderByTargetIdAndOrderedSub(String targetId, String orderedSub);
}
