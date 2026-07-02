package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCommandServiceImplV1 implements OrderCommandServiceV1 {
  private final Clock clock;
  private final OrderFactory factory;
  private final OrderAtomicRepositoryV1 orderAtomicRepository;
  private final OrderTxnRepositoryV2 orderTxnRepository;

  @Override
  public Order prepare(DraftPrepareCommand cmd) {
    Instant now = getNow();
    if (cmd.isOverwrite()) {
      orderTxnRepository.prepareOverwrite(cmd, now);
    } else {
      try {
        orderTxnRepository.prepareNew(cmd, now);
      } catch (OrderCustomException e) {
        if (e.getCode() == OrderExceptionCode.CONFLICT) {
          orderTxnRepository.prepareReuse(cmd, now);
        } else {
          throw e;
        }
      }
    }

    return factory.fromDraft(
        cmd.getCurrentOrderId(),
        cmd.getOrderType(),
        cmd.getIdempotencyKey(),
        cmd.getTargetId(),
        cmd.getQuantity(),
        cmd.getOrderedSub(),
        cmd.getRecipientName(),
        cmd.getRecipientAddress(),
        cmd.getRecipientPhoneNumber(),
        cmd.getShippingMemo(),
        cmd.getAmount(),
        now);
  }

  @Override
  public Order cancel(CancelTxnCommand cmd) {
    return orderTxnRepository.cancel(cmd, getNow());
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd) {
    return orderTxnRepository.patch(cmd, getNow());
  }

  @Override
  public Order markPaidIfAwaitingPayment(String orderId) {
    return orderAtomicRepository.markPaidIfAwaitingPayment(orderId);
  }

  @Override
  public Order markStatusIfAwaitingPayment(String orderId, String nextStatus) {
    OrderStatus.findByCodeOrName(nextStatus)
        .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.INVALID_STATUS));
    return orderAtomicRepository.markStatusIfAwaitingPayment(orderId, nextStatus);
  }

  @Override
  public Order refund(RefundSyncOrderCommand cmd) {
    return orderTxnRepository.refundSync(cmd, getNow());
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command) {
    orderAtomicRepository.softDeleteOrRestore(command, getNow());
  }
  
  private Instant getNow(){
    return Instant.now(clock);
  }
}
