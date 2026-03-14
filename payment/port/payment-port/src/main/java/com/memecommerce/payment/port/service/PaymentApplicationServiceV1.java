package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;

public interface PaymentApplicationServiceV1 {

/** PG confirm 성공 → 내부 결제 확정 트랜잭션 + Outbox 발행
 - 목적: "PG에서 승인된 결제"를 내부 영속화하고, 후속 도메인 변경(재고/예약/주문 상태)을 비동기로 연결한다.
 - 트랜잭션(강일관성) 범위: Payment(PENDING/PAID 상태 전이) 저장 + PaymentOutbox(PAYMENT_CONFIRMED) Put
   * PaymentOutbox는 멱등 Put이며, DDB Streams/SQS 등을 통해 비동기로 소비된다.

 - 비동기(Outbox 소비자)에서 처리할 일(결제 확정 후속 처리):
   1) InventoryReservation 상태 전이: HELD -> CONSUMED(또는 CONSUME)
   2) Inventory 수량 감소: reservedQty 만큼 차감
   3) Order 상태 전이: PREPARE -> PAID
   4) (필요시) Payment 상태 최종 전이: PENDING -> PAID (혹은 confirmSync에서 이미 처리)

 - 실패 처리 원칙:
   * PG confirm 자체가 실패이면(위 3-1 분기) Payment=FAILED 저장 후 즉시 반환.
   * "후속 처리(예약/재고/주문) 비동기 단계"에서 실패하면:
       - 해당 소비자에서 보상/복구용 Outbox(예: RefundOutbox 또는 OrderOutbox)를 발행하여
         Refund/Cancel 워크플로우(RefundStreamHandler 등)를 트리거한다.
       - 이 경우의 실패는 "confirm API 호출 자체의 실패"가 아니라 "후속 비동기 워크플로우 실패"로 다룬다.*/

  ConfirmTossPaymentResult confirm(ConfirmPaymentCommand command);
}
