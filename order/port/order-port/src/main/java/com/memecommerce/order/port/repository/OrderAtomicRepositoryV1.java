package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;

public interface OrderAtomicRepositoryV1 {
  Order markPaidIfAwaitingPayment(String orderId);
  void softDeleteOrRestore(DeleteRestoreCommand command, Instant now);
}
