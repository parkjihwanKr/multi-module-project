package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.plan.CheckoutOrderPlan;
import com.memecommerce.order.app.plan.CheckoutOrderPlan.StockAction;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.plan.RefundOrderPlan;
import com.memecommerce.order.app.plan.UpdateOrderPlan;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;
import com.memecommerce.order.port.usecase.general.result.CreateOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.txn.result.UpdateTxnResult;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.usecase.query.UpdatePaymentQuery;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2
    implements OrderApplicationServiceV2, OrderEventApplicationServiceV1 {

  // 영역 내의 서비스
  private final OrderPolicies policies;
  private final OrderServiceV1 orderService;
  // 읽기 전용
  private final OrderQueryServiceV1 orderQueryService;
  // 쓰기 전용
  private final OrderCommandServiceV1 orderCommandService;
  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;
  private final RefundOrderOutboxProcessorServiceV1 refundOutboxProcessorService;
  // Outbox 비동기 SQS 처리
  private final OrderOutboxCompensateServiceV1 orderOutboxCompensateService;

  // 외부 영역 포트
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 InventoryCommandOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;

  @Deprecated(since = "2026-02-25", forRemoval = true)
  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    // 1) 사용자 검증 + 프로필 스냅샷
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo()))
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    else
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    // 2) 상품 스냅샷(판매중)
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 중복 PREPARE 여부(정책 분기용)
    Optional<Order> existingOpt =
        orderQueryService.findPrepareByProductIdAndSub(request.getProductId(), request.getOrderedSub());

    // 4) plan
    PrepareOrderPlan plan =
        policies.getPrepare().plan(request, productSnapshot, existingOpt, userSnapshot);

    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = request.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      // 1) reservation hold
      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot
            = inventoryReservationCommandOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      // 2) inventory delta
      if (plan.getInventoryAction() == InventoryAction.APPLY_DELTA) {
        long delta = plan.getInventoryDelta();
        if (delta != 0L) {
          InventoryCommandOutboundPort.reserved(productId, delta);
          inventoryApplied = true;
          appliedDelta = delta;
        }
      }

      // 3) order draft write
      Order order = orderCommandService.prepareDraft(plan.getOrderCommand());

      // 4) 응답 뷰
      Long ttl = (inventoryReservationSnapshot == null)
          ? null : inventoryReservationSnapshot.getTtl();
      assert ttl != null;
      return PrepareOrderResponse.from(order, ttl, plan.isDuplicated());

    } catch (Exception e) {
      // 보상 로직
      boolean invRollbackFailed = false;
      boolean holdRollbackFailed = false;

      // (A) 재고 롤백
      if (inventoryApplied) {
        try {
          InventoryCommandOutboundPort.reserved(productId, -appliedDelta);
        } catch (Exception ignore) {
          invRollbackFailed = true;
        }
      }

      // (B) 재고 예약 롤백
      if (holdDone) {
        try {
          inventoryReservationCommandOutboundPort.release(plan.getReservationCommand());
        } catch (Exception ignore) {
          holdRollbackFailed = true;
        }
      }

      // best-effort 보상이 “하나라도 실패”하면 outbox put
      if (invRollbackFailed || holdRollbackFailed) {
        String orderId = plan.getOrderCommand().getCurrentOrderId();

        orderOutboxCompensateService.request(
            OrderOutboxPrepareCompensateRequest.of(
                orderId,
                plan.getOrderCommand().getIdempotencyKey(),
                productId,
                request.getOrderedSub(),
                plan.getReservationCommand().getReserveQty(),
                plan.getPrepareMode(),
                appliedDelta,
                holdDone,
                inventoryApplied,
                invRollbackFailed,
                holdRollbackFailed
            )
        );
      }

      throw e;
    }
  }

  // 주문 생성을 PG사의 'PAID'와 Payment Entity를 생성 하면, 비동기적으로 Order 추가
  @Deprecated(since = "2026-01-24", forRemoval = true)
  @Override
  public CreateOrderResult create(CreateOrderCommand command){
    userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    ProductSnapshot productSnapshot
        = productQueryOutboundPort.findOnSaleSnapshotById(command.getProductId());

    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getId());

    CreateOrderPlan plan = policies.getCreate().plan(command, productSnapshot, existingOpt);

    Order order = null;
    //orderTxnRepository.create(plan.getTxnCommand());

    return CreateOrderResult.from(order);
  }

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    // 1) 사용자 검증
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    // 2) 상품 조회
    ProductSnapshot productSnapshot
        = productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 주문 조회(존재성 책임은 여기)
    Order order = orderQueryService.findByIdAndSub(request.getId(), request.getOrderedSub());
    // 3-1) 취소된 상태라면, 미리 반환
    if (order.getStatus().equals(OrderStatus.CANCELLED)) return CancelOrderResponse.from(order);

    // 4) 정책: 파라미터/상태/사유 검증 + txn spec 조립, OrderStatus.PREPARE 상태만 가능
    CancelOrderPlan plan = policies.getCancel().plan(request, order);

    // 5) 주문 취소 트랜잭션 실행
    Order cancelled = orderCommandService.cancelSync(plan.getTxnCommand());

    // 6) 주문 취소 결과 반환
    return CancelOrderResponse.from(cancelled);
  }

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request) {
    // 1) 사용자 검증 - Seller
    userOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 나의 상품 주문 페이지 조회
    PageResult<Order> myProductOrderPageResult
        = orderService.getMyProductOrderPage(
        request.getSub(), request.getStatus(), request.getPageRequest());

    // 3) 나의 상품 주문 페이지 반환
    return myProductOrderPageResult.mapItems(
        GetMyProductOrderResult::toGetMyProductOrderResult);
  }

  @Override
  public UpdateOrderResponse update(UpdateOrderRequest request) {
    // 1) 사용자 검증 - USER
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    // 2) Order의 상태가 유효한지 확인 - idempotencyKey, orderId가 일치하는 주문 확인
    Order order = orderService.findValidOrder(
        request.getId(), request.getIdempotencyKey(), request.getOrderedSub());

    // 3) Order에 존재하는 상품이 판매 중인지 확인
    ProductSnapshot productSnapshot
        = productQueryOutboundPort.findOnSaleSnapshotById(order.getProductId());

    // 4) 수정 정책 확인
    UpdateOrderPlan plan
        = policies.getUpdate().plan(request, order, productSnapshot);

    // 5) 주문 수정 결과 반환
    UpdateTxnResult result = null;
    // orderTxnRepository.update(plan.getTxnCommand());

    // 6) 주문 수정 결과 반환
    return UpdateOrderResponse.from(result);
  }

  // refundSync :
  //  - Order 상태를 REFUND_REQUEST 수정
  //  - PG사의 Payment 환불 요청
  //  - PAYMENT 상태를 변경 (미정)
  //  - OrderOutbox를 저장 (refundAsync로 가기 위한 처리)
  // refundAsync :
  //  - PG사의 환불 완료 응답을 받음.
  //  - PAYMENT 상태 변경 (환불 완료와 같은 상태 추가)
  //  - Order 상태를 REFUNDED로 수정
  //  - OrderOutbox REFUND_COMPLETED와 같은 상태로 수정
  @Override
  @Deprecated
  public RefundOrderResponse refund(RefundOrderRequest request) {
    // 1) 사용자 검증 - SELLER
    userOutboundPort.validateSellerOrThrow(request.getSub());

    // 2) 상품이 판매 중인지 확인 - 판매 중이지 않더라고 환불은 되어야함.
    ProductSnapshot productSnapshot
        = productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 특정 상태의 주문인지 조회 - OrderStatus.SHIPPING,PAID 및 요구한 수량 체크
    Order order
        = orderQueryService.findUnCompletedExceptPrepare(
            request.getOrderId(), request.getIdempotencyKey(), request.getSub());

    // 4) 현재 Payment 엔티티에는 결제된 상태인지? - Payment 상태 최신화 및 PG사 조회
    // PaymentSnapshot confirmPaymentSnapshot
    //     = paymentQueryOutboundPort.find(
    //         GetPaymentQuery.of(order.getId(), productSnapshot.getId(), request.getPaymentKey()));

    // 5) 환불 정책에 위배 되는 것이 없는지? - SHIPPING 70%(확장성 염두), PAID 100%(전액 환불 정책)
    RefundOrderPlan plan
        = policies.getRefund().plan(request, order, productSnapshot);

    // 6) 현재 7,8에 해당하는 것을 order outbox에 넣어서 async으로 돌림. -일단 적어놓기만 함.
    // RefundTxnResult result = orderCommandService.refundSync();

    // 7) 정책에 맞다면, plan에 근거하여 환불
    // PaymentSnapshot refundPaymentSnapshot
    //     = paymentCommandOutboundPort.refund(
    //    RefundPaymentCommand.of(order.getId(), productSnapshot.getId(), command.getPaymentKey()));

    // 8) Order 최신화

    // 9) 주문 환불 결과 반환
    // return RefundOrderResult.from(result);
    return null;
  }

  // refundSync :
  //  - Order 상태를 REFUNDING으로 수정
  //  - PAYMENT 상태를 변경 PENDING -> REFUNDING
  //  - OrderOutbox를 저장 (refundAsync로 가기 위한 처리)
  @Override
  public RefundOrderResponse refundSync(RefundOrderRequest request) {
    // 1) 사용자 검증
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 결제 상태 변경 - Payment의 IdempotencyKey는 payment.paymentIntentId임
    PaymentSnapshot paymentSnapshot
        = paymentQueryOutboundPort.updateRefund(
            UpdatePaymentQuery.of(request.getOrderId(), request.getProductId(),
        request.getPaymentKey(), request.getIdempotencyKey()));

    // 3) 주문 상태 및 Outbox 처리 : OrderStatus.REFUNDING, OrderOutbox 요청
    orderCommandService.refundSync(
            RefundSyncOrderCommand.of(
                request.getSub(), request.getOrderId(), request.getProductId(),
                request.getIdempotencyKey(), request.getReasonCode(), request.getStatus()));

    // 4) 응답 반환 - 필요성을 아직 못 느낌.
    return RefundOrderResponse.from();
  }

  // refundAsync -> consume
  // refundSync는 PaymentStatus.REFUNDING으로 수정한 상태
  @Override
  public void consume(ConsumeOrderOutboxRequest request) {
    for (var message : request.messages()) {
      // 1-1) infra 내부에서만 알아볼 수 있는 map을 처리한 뒤, app 계층에서 처리
      //   orderOutbox, orderId, productId 필요 필드 추가 예정
      ConsumeOrderOutboxMessageResult messageResult
          = orderOutboxProcessorService.convertToMessageResult(message);

      // 1-2) 필요 필드 초기화 : id는 변경될 이유 없음.
      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      if (!orderOutboxProcessorService.tryMarkProcessing(outboxId)) continue;

      // 2) 주문 선 조회 - REFUNDING인지 확인
      //  refundIdemKey는 refundSync에서 새로 발급 받은 IdempotencyKey를 통해,
      //  처리가 됨, 이는 기존의 idemKey는 모두 삭제
      Order order = orderQueryService.findRefundingOrderById(orderId);
      final String refundIdemKey = order.getIdempotencyKey();

      // 3) 결제 선 조회 후, pg사 환불 요청 -> Toss에서 요구하는 paymentKey를 알 수 없기에
      //  - 여기서 PG사의 환불 요청이 끝나고, Payment의 엔티티 또한 환불 완료 상태 변경
      RefundPaymentSnapshot refundPaymentSnapshot =
          paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));
      PaymentSnapshot pgPaymentSnapshot
          = paymentCommandOutboundPort.refund(
              RefundPaymentCommand.from(refundPaymentSnapshot, order.getCancelReason().getDisplay()));

      // 4) 재고 락 완료 상태 변경
      final Long productQty = order.getQuantity();
      InventoryReservationSnapshot inventoryReservationSnapshot
          = inventoryReservationCommandOutboundPort.confirm(
              ConfirmInventoryReservationCommand.of(productId, orderId, productQty, refundIdemKey));

      // 5) 재고 감소 및 완료 처리
      InventorySnapshot inventorySnapshot
          = InventoryCommandOutboundPort.consume(productId, order.getQuantity());

      // 6) 응답 반환 - 필요시의 처리, 위에서
    }
  }

  public void consumeRefund(ConsumeOrderOutboxRequest request) {
    for (var message : request.messages()) {

      ConsumeOrderOutboxMessageResult messageResult =
          refundOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      if (!refundOutboxProcessorService.tryMarkProcessing(outboxId)) continue;

      try {
        // 1) 주문 조회 - REFUNDING인지 확인
        Order order = orderQueryService.findRefundingOrderById(orderId);
        final String refundIdemKey = order.getIdempotencyKey();

        // 2) 결제 조회 + PG 환불 요청 + Payment 상태 변경
        RefundPaymentSnapshot refundPaymentSnapshot =
            paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));

        PaymentSnapshot pgPaymentSnapshot =
            paymentCommandOutboundPort.refund(
                RefundPaymentCommand.from(refundPaymentSnapshot, order.getCancelReason().getDisplay()));

        // 3) 예약 확정
        final Long productQty = order.getQuantity();
        InventoryReservationSnapshot reservationSnapshot =
            inventoryReservationCommandOutboundPort.confirm(
                ConfirmInventoryReservationCommand.of(productId, orderId, productQty, refundIdemKey));

        // 4) 재고 consume
        InventorySnapshot inventorySnapshot =
            InventoryCommandOutboundPort.consume(productId, order.getQuantity());

        // 5) OrderOutbox DONE 및 Order 상태 REFUNDING -> REFUNDED 상태 수정
        refundOutboxProcessorService.markDone(orderId, refundIdemKey, outboxId);

      } catch (Exception ex) {
        refundOutboxProcessorService.markFailed(
            outboxId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw ex; // 재시도 -> maxReceiveCount -> DLQ
      }
    }
  }

  @Override
  public CheckoutOrderResponse checkout(CheckoutOrderRequest request) {
    // 1) 사용자 검증 + 프로필 스냅샷
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo()))
      // validate 로직까지 같이 처리 하고 있음.
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    else
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    // 2) 상품 스냅샷(판매중)
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 중복 PREPARE 여부(정책 분기용) -> 의미 변경
    Optional<Order> existingOpt =
        orderQueryService.exist(request.getProductId(), request.getOrderedSub());
        // orderQueryService.findPrepareByProductIdAndSub(request.getProductId(), request.getOrderedSub());

    // 4) plan
    CheckoutOrderPlan plan =
        policies.getCheckout().plan(request, productSnapshot, existingOpt, userSnapshot);
    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = request.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      // 1) reservation hold
      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot
            = inventoryReservationCommandOutboundPort.hold(
            plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      // 2) inventory delta
      if (plan.getStockAction() == StockAction.APPLY_DELTA) {
        long delta = plan.getInventoryDelta();
        if (delta != 0L) {
          InventoryCommandOutboundPort.reserved(productId, delta);
          inventoryApplied = true;
          appliedDelta = delta;
        }
      }

      // 3) order draft write
      Order order = orderCommandService.prepareDraft(plan.getOrderCommand());

      // 4) 응답 뷰
      Long ttl = (inventoryReservationSnapshot == null)
          ? null : inventoryReservationSnapshot.getTtl();
      assert ttl != null;
      return CheckoutOrderResponse.from(
          order, plan.getPrepareMode(),
          plan.isDuplicated(), inventoryReservationSnapshot.getTtl());

    } catch (Exception e) {
      // 보상 로직
      boolean invRollbackFailed = false;
      boolean holdRollbackFailed = false;

      // (A) 재고 롤백
      if (inventoryApplied) {
        try {
          InventoryCommandOutboundPort.reserved(productId, -appliedDelta);
        } catch (Exception ignore) {
          invRollbackFailed = true;
        }
      }

      // (B) 재고 예약 롤백
      if (holdDone) {
        try {
          inventoryReservationCommandOutboundPort.release(plan.getReservationCommand());
        } catch (Exception ignore) {
          holdRollbackFailed = true;
        }
      }

      // best-effort 보상이 “하나라도 실패”하면 outbox put
      if (invRollbackFailed || holdRollbackFailed) {
        String orderId = plan.getOrderCommand().getCurrentOrderId();

        orderOutboxCompensateService.request(
            OrderOutboxPrepareCompensateRequest.of(
                orderId,
                plan.getOrderCommand().getIdempotencyKey(),
                productId,
                request.getOrderedSub(),
                plan.getReservationCommand().getReserveQty(),
                plan.getPrepareMode(),
                appliedDelta,
                holdDone,
                inventoryApplied,
                invRollbackFailed,
                holdRollbackFailed
            )
        );
      }

      throw e;
    }
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    // 1) 사용자 확인
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 주문 조회
    Order order = orderQueryService.findById(request.getId());

    // 3) 주문 삭제/재활성화 정책 확인
    DeleteRestoreOrderPlan plan = policies.getDeleteRestore().plan(request, order);

    // 4) 플래그에 따른 주문 삭제/재활성화 요청
    orderCommandService.softDeleteOrRestore(
        DeleteRestoreCommand.of(plan.getOrderId(), plan.isFlag(), plan.getExpectedVer()));
  }
}
