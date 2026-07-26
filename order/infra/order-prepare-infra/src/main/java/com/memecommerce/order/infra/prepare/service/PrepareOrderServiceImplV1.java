package com.memecommerce.order.infra.prepare.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.prepare.repository.PrepareOrderRepositoryV1;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderServiceImplV1 implements PrepareOrderServiceV1 {

  private final Clock clock;
  private final OrderFactory factory;
  private final PrepareOrderRepositoryV1 prepareOrderRepository;

  @Override
  public Order prepare(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);
    if (cmd.isOverwrite()) {
      prepareOrderRepository.prepareOverwrite(cmd, now);
    } else {
      try {
        prepareOrderRepository.prepareNew(cmd, now);
      } catch (OrderCustomException e) {
        if (e.getCode() == OrderExceptionCode.CONFLICT) {
          prepareOrderRepository.prepareReuse(cmd, now);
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
        cmd.getUnitPrice(),
        cmd.getTotalPrice(),
        now);
  }


  @Override
  public Optional<Order> findPendingOrderByTargetIdAndOrderedSub(String targetId, String orderedSub) {
    Optional<Order> orderOpt = prepareOrderRepository.existingOrderOpt(targetId, orderedSub);
    boolean existingPaymentPending =
        orderOpt.isPresent() && orderOpt.get().getStatus().equals(OrderStatus.PAYMENT_PENDING);
    return existingPaymentPending ? orderOpt : Optional.empty();
  }
}
