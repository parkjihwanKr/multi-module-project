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
  public Order prepareDraft(DraftPrepareCommand cmd) {
    // 1) 분기/판단은 Service에서
    Instant now = Instant.now(clock);
    if (cmd.isOverwrite()) {
      orderTxnRepository.prepareOverwrite(cmd, now);
    } else {
      try {
        orderTxnRepository.prepareNew(cmd, now);
      } catch (OrderCustomException e) {
        // NEW 실패(CONFLICT)면 "idem 조건 충족 시" REUSE 허용
        if (e.getCode() == OrderExceptionCode.CONFLICT) {
          orderTxnRepository.prepareReuse(cmd, now);
        } else {
          throw e;
        }
      }
    }

    // 2) 리턴은 Projection이 아니라 domain Order로 (App에서 Result 조립)
    return factory.fromDraft(
        cmd.getCurrentOrderId(),
        cmd.getIdempotencyKey(),
        cmd.getProductId(),
        cmd.getQuantity(),
        cmd.getOrderedSub(),
        cmd.getRecipientName(),
        cmd.getRecipientAddress(),
        cmd.getRecipientPhoneNumber(),
        cmd.getShippingMemo()
    );
  }

  @Override
  public Order cancelSync(CancelTxnCommand cmd) {
    // 1) 실제 DDB 원자 갱신은 TxnRepository가 담당
    //    - 조건: id exists + orderedSub 일치 + status=PREPARE (+ idem 일치/멱등)
    return orderTxnRepository.cancel(cmd, Instant.now(clock));
  }

  @Override
  public void refundSync(RefundSyncOrderCommand cmd) {
    // 1) Order SHIPPING, PAID 상태만 허용
    if (!OrderStatus.isAllowedRefundStatus(cmd.getStatus()))
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);

    // 2) 환불 동기 요청
    orderTxnRepository.refundSync(cmd, Instant.now(clock));
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) flag에 따른 softDelete/Restore 요청
    orderAtomicRepository.softDeleteOrRestore(command, now);
  }
}
