package com.memecommerce.order.port.service.prepare;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.util.Optional;

public interface PrepareOrderServiceV1 {
  Order prepare(DraftPrepareCommand cmd);
  Optional<Order> findPendingOrderByTargetIdAndOrderedSub(String targetId, String orderedSub);
}
