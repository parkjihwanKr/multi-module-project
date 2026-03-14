package com.memecommerce.payment.app.service;

import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyPaymentCommand;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.query.CreatePaymentQuery;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.query.ReleaseInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentApplicationServiceImplV1
    implements PaymentApplicationServiceV1, PaymentEventApplicationServiceV1 {
  private final PaymentQueryServiceV1 paymentQueryService;
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;

  // 외부 포트
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort;

  // PG사의 결제 요청, 내부 엔티티 초안 저장, 결과 반환
  // - 이후 outbox를 통한 재고, 재고 예약, 주문 상태 변경, 결제 상태 변경
  // - 성공 시, PaymentStatus : PENDING
  // - 실패 시, PaymentStatus : FAILED
  @Override
  public ConfirmTossPaymentResult confirm(ConfirmPaymentCommand command) {
    // 1) Order 존재 유무 및 검증 - OrderStatus.PREPARE
    // Order를 '재고 예약'한 상태
    OrderSnapshot orderSnapshot
        = orderQueryOutboundPort.findByIdAndValidIdempotencyKey(
            command.getOrderId(), command.getIdempotencyKey());

    // 2) 재고 예약이 존재하는지 확인
    InventoryReservationSnapshot inventoryReservationSnapshot
        = inventoryReservationQueryOutboundPort.find(
            GetInventoryReservationQuery.of(
                orderSnapshot.getId(), orderSnapshot.getProductQty()));

    // 3) Payment Confirm을 외부 PG에 요청
    ConfirmProviderResult providerConfirmResult
        = paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.from(
                command, inventoryReservationSnapshot.getProductId(),
                orderSnapshot.getPrice(), inventoryReservationSnapshot.getReservedQty()));

    // 3-1) 실패 상태의 저장 및 리턴
    if(providerConfirmResult.getProviderStatus().equals("FAILED")) {
      Payment failedPayment
          = paymentQueryService.save(CreatePaymentQuery.of(
          orderSnapshot.getId(),
          orderSnapshot.getIdempotencyKey(),
          orderSnapshot.getProductId(),
          orderSnapshot.getPrice(),
          orderSnapshot.getProductQty(),
          providerConfirmResult.getProvider(),
          providerConfirmResult.getProviderPaymentKey(),
          providerConfirmResult.getProviderStatus()));
      return ConfirmTossPaymentResult.failedFrom(failedPayment);
    }

    // 4) PG사의 결제 요청 성공에 따른 결과를 내부 DB에 저장 및 outbox 처리
    Payment payment = paymentCommandService.confirmSync(
        ConfirmPaymentCommand.of(
            orderSnapshot.getId(),
            orderSnapshot.getProductId(),
            orderSnapshot.getIdempotencyKey(),
            providerConfirmResult.getProvider(),
            providerConfirmResult.getProviderPaymentKey(),
            providerConfirmResult.getCurrency(),
            providerConfirmResult.getAmount(),
            providerConfirmResult.getMethod(),
            providerConfirmResult.getApprovedAt(),
            orderSnapshot.getProductQty(),
            providerConfirmResult.getRawReceipt()
        ));

    // 5) 응답 반환 ConfirmTossPaymentResult -> ConfirmPaymentResult로 수정
    return ConfirmTossPaymentResult.of(
        payment, orderSnapshot.getStatus(), inventoryReservationSnapshot.getStatus());
  }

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
        inventoryReservationQueryOutboundPort.release(
            ReleaseInventoryReservationQuery.of(orderId, idempotencyKey));

        // 4) 재고 반영(도메인 정책에 따라 reserved/total/available 정리)
        //  - 핫딜 병목은 여기서 많이 발생하므로,
        //    FIFO groupId를 orderId(현재) 또는 productId(개선)로 직렬화하면 충돌이 줄어든다.
        InventorySnapshot inventorySnapshot =
            inventoryQueryOutboundPort.consume(productId, productQty);

        // 5) 품절 시 상품 상태 변경
        //  - 재고가 0이 된 순간에만 상태 변경
        if (inventorySnapshot.getAvailableQty() == 0L) {
          productQueryOutboundPort.updateSoldOut(inventorySnapshot.getProductId());
        }

        // 6) 주문 상태 변경
        //  - 결제 확정 후속 처리이므로 주문을 PAID(또는 다음 상태)로 전이
        OrderSnapshot orderSnapshot =
            orderQueryOutboundPort.updateStatus(orderId);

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
