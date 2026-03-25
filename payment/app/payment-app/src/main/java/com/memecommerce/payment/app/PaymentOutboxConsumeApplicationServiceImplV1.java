package com.memecommerce.payment.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.query.ReleaseInventoryReservationQuery;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;

  // 외부 포트
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;
  private final OrderCommandOutboundPortV1 orderCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  // private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;

  @Override
  public void consume(ConsumePaymentOutboxCommand cmd) {
    // 0) 최소 검증
    if (cmd == null || cmd.getEvents() == null || cmd.getEvents().isEmpty())
      return;

    // 1) Outbox 이벤트 단위 처리
    //  - SQS는 at-least-once이므로 중복 소비 가능
    //  - outboxId 기준으로 PENDING -> PROCESSING claim을 먼저 잡고,
    //    claim 성공한 이벤트만 후속 비즈니스를 수행한다.
    for (var event : cmd.getEvents()) {

      String outboxId = event.getOutboxId();
      String orderId = event.getOrderId();
      String idempotencyKey = event.getIdempotencyKey();
      String productId = event.getProductId();
      Long productQty = event.getProductQty();

      // 2) outboxId 단건 consume(멱등 가드)
      //  - 이미 DONE/FAILED 이거나, 다른 워커가 처리 중이면 skip
      boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
      if (!claimed) continue;

      try {
        // 3) 재고 예약 해제(= reservedQty 감소)
        //  - PREPARE에서 이미 availQty 감소가 반영되어 있으므로,
        //    여기서는 availQty를 늘리지 않는다.
        //  - 이미 CONSUME(완료) 상태라면 "이상행동/중복처리"로 예외가 날 수 있으며,
        //    그 경우 outbox는 FAILED로 전이시켜 관측/조치 가능하도록 한다.

        /*
        * String prevOrderId, String currentOrderId, String productId, Long reserveQty,
          Duration ttl, String orderedSub, String idempotencyKey*/
        // TODO : 여기 무조건 수정 해야함.
        inventoryReservationCommandOutboundPort.release(
            HoldInventoryReservationCommand.of(
                null, orderId, productId, productQty,
                Duration.ofMinutes(10), null, idempotencyKey));

        // 4) 재고 반영(도메인 정책에 따라 reserved/total/available 정리)
        //  - 핫딜 병목은 여기서 많이 발생하므로,
        //    FIFO groupId를 orderId(현재) 또는 productId(개선)로 직렬화하면 충돌이 줄어든다.
        InventorySnapshot inventorySnapshot =
            inventoryCommandOutboundPort.consume(productId, productQty);

        // 5) 품절 시 상품 상태 변경
        //  - 재고가 0이 된 순간에만 상태 변경
        if (inventorySnapshot.getAvailableQty() == 0L)
          productCommandOutboundPort.updateSoldOut(inventorySnapshot.getProductId());

        // 6) 주문 상태 변경
        //  - 결제 확정 후속 처리이므로 주문을 PAID(또는 다음 상태)로 전이
        OrderSnapshot orderSnapshot =
            orderCommandOutboundPort.updateStatus(orderId);

        // 7) 결제 상태 변경 + outbox DONE(비동기 확정)
        //  - confirmAsync 내부에서 payment 상태 갱신 + outboxId DONE을 함께 처리하는 구조
        paymentCommandService.confirmAsync(orderSnapshot.getId(), outboxId);

      } catch (Exception e) {
        // 9) 실패 시 outbox FAILED로 마킹하고, 예외를 던져 재시도/DLQ 흐름으로 넘긴다.
        //  - 운영 정책에 따라 여기서 swallow 할 수도 있으나,
        //    기본은 throw 해서 재시도에 맡기는 편이 안전하다.
        paymentOutboxProcessorService.markFailed(outboxId);
        throw e;
      }
    }
  }
}
