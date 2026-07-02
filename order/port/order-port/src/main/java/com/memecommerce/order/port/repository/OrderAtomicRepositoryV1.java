package com.memecommerce.order.port.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;

public interface OrderAtomicRepositoryV1 {
  void prepare(Order order);
  Order updateOnCreate(Order order);
  Order markPaid(Order order);
  Order markCancelled(Order order);
  void markDeleted(Order order);
  Order markPaidIfAwaitingPayment(String orderId);
  Order markStatusIfAwaitingPayment(String orderId, String nextStatus);
  void softDeleteOrRestore(DeleteRestoreCommand command, Instant now);
}
