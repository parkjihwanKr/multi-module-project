package com.memecommerce.order.infra.prepare.service;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.ddb.mapper.OrderLinesCommandMapper;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.prepare.repository.PrepareOrderDdbAdapterV1;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderServiceImplV1 implements PrepareOrderServiceV1 {

  private final Clock clock;
  private final OrderFactory orderFactory;
  private final PrepareOrderDdbAdapterV1 adapter;

  @Override
  public Order prepare(DraftPrepareCommand cmd) {
    try {
      return prepareInternal(cmd);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 저장 처리에 실패했습니다.", exception);
    }
  }

  private Order prepareInternal(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);
    if (cmd.isOverwrite()) {
      adapter.prepareOverwrite(cmd, now);
    } else {
      try {
        adapter.prepareNew(cmd, now);
      } catch (OrderCustomException e) {
        if (e.getCode() == OrderExceptionCode.CONFLICT) {
          adapter.prepareReuse(cmd, now);
        } else {
          throw e;
        }
      }
    }

    return orderFactory.fromDraft(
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
  public Optional<Order> getPreparedOrder(String orderId) {
    try {
      return getPreparedOrderInternal(orderId);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 저장 처리에 실패했습니다.", exception);
    }
  }

  private Optional<Order> getPreparedOrderInternal(String orderId) {
    return adapter.getPreparedOrder(orderId);
  }

  @Override
  public Order prepareLines(PrepareOrderLinesCommand command) {
    try {
      return prepareLinesInternal(command);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 저장 처리에 실패했습니다.", exception);
    }
  }

  private Order prepareLinesInternal(PrepareOrderLinesCommand command) {
    Instant now = Instant.now(clock);

    Order prepared = orderFactory.prepared(OrderLinesCommandMapper.toDraft(command), now);
    return adapter.prepareLines(prepared);
  }

  @Override
  public Optional<Order> findPendingOrderByTargetIdAndOrderedSub(String targetId, String orderedSub) {
    try {
      return findPendingOrderByTargetIdAndOrderedSubInternal(targetId, orderedSub);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 저장 처리에 실패했습니다.", exception);
    }
  }

  private Optional<Order> findPendingOrderByTargetIdAndOrderedSubInternal(String targetId, String orderedSub) {
    Optional<Order> orderOpt = adapter.existingOrderOpt(targetId, orderedSub);
    boolean existingPaymentPending =
        orderOpt.isPresent() && orderOpt.get().getStatus().equals(OrderStatus.PAYMENT_PENDING);
    return existingPaymentPending ? orderOpt : Optional.empty();
  }
}
