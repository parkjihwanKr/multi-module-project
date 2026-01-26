package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCommandServiceImplV1 implements OrderCommandServiceV1 {

  private final OrderFactory orderFactory;

  private final OrderTxnRepositoryV2 orderTxnRepository;

  @Override
  public Order prepareDraft(DraftPrepareCommand cmd) {
    // 1) 분기/판단은 Service에서
    if (cmd.isOverwrite()) {
      orderTxnRepository.prepareOverwrite(cmd);
    } else {
      try {
        orderTxnRepository.prepareNew(cmd);
      } catch (OrderCustomException e) {
        // NEW 실패(CONFLICT)면 "idem 조건 충족 시" REUSE 허용
        if (e.getCode() == OrderExceptionCode.CONFLICT) {
          orderTxnRepository.prepareReuse(cmd);
        } else {
          throw e;
        }
      }
    }

    // 2) 리턴은 Projection이 아니라 domain Order로 (App에서 Result 조립)
    return orderFactory.fromDraft(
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
    return orderTxnRepository.cancel(cmd);
  }
}
