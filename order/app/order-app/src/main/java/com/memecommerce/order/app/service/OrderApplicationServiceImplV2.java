package com.memecommerce.order.app.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.plan.UpdateOrderPlan;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.general.command.CancelOrderCommand;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.command.GetMyProductOrderPageCommand;
import com.memecommerce.order.port.usecase.general.command.PrepareOrderCommand;
import com.memecommerce.order.port.usecase.general.command.UpdateOrderCommand;
import com.memecommerce.order.port.usecase.general.result.CancelOrderResult;
import com.memecommerce.order.port.usecase.general.result.CreateOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.general.result.PrepareOrderResult;
import com.memecommerce.order.port.usecase.general.result.UpdateOrderResult;
import com.memecommerce.order.port.usecase.txn.result.UpdateTxnResult;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  // 영역 내의 서비스
  private final OrderPolicies policies;
  private final OrderServiceV1 orderService;
  // 읽기 전용
  private final OrderQueryServiceV1 orderQueryService;
  // 쓰기 전용
  private final OrderCommandServiceV1 orderCommandService;
  // Outbox 비동기 SQS 처리
  private final OrderOutboxCompensateServiceV1 orderOutboxCompensateService;

  // 외부 영역 포트
  private final UserOutboundPortV1 userOutboundPort;
  private final ProductOutboundPortV1 productOutboundPort;
  private final InventoryReservationOutboundPortV1 inventoryReservationOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryOutboundPort;

  @Override
  public PrepareOrderResult prepare(PrepareOrderCommand command) {
    // 1) 사용자 검증 + 프로필 스냅샷
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(command.getUseProfileShippingInfo()))
      userSnapshot = userOutboundPort.getUserSnapshot(command.getOrderedSub());
    else
      userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    // 2) 상품 스냅샷(판매중)
    ProductSnapshot productSnapshot =
        productOutboundPort.findOnSaleSnapshotById(command.getProductId());

    // 3) 중복 PREPARE 여부(정책 분기용)
    Optional<Order> existingOpt =
        orderQueryService.findPrepareByProductIdAndSub(command.getProductId(), command.getOrderedSub());

    // 4) plan
    PrepareOrderPlan plan =
        policies.getPrepare().plan(command, productSnapshot, existingOpt, userSnapshot);

    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = command.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      // 1) reservation hold
      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot
            = inventoryReservationOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      // 2) inventory delta
      if (plan.getInventoryAction() == InventoryAction.APPLY_DELTA) {
        long delta = plan.getInventoryDelta();
        if (delta != 0L) {
          inventoryOutboundPort.applyReservedDelta(productId, delta);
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
      return PrepareOrderResult.from(order, ttl, plan.isDuplicated());

    } catch (Exception e) {
      // 보상 로직
      boolean invRollbackFailed = false;
      boolean holdRollbackFailed = false;

      // (A) 재고 롤백
      if (inventoryApplied) {
        try {
          inventoryOutboundPort.applyReservedDelta(productId, -appliedDelta);
        } catch (Exception ignore) {
          invRollbackFailed = true;
        }
      }

      // (B) 재고 예약 롤백
      if (holdDone) {
        try {
          inventoryReservationOutboundPort.release(plan.getReservationCommand());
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
                command.getOrderedSub(),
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
        = productOutboundPort.findOnSaleSnapshotById(command.getProductId());

    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getId());

    CreateOrderPlan plan = policies.getCreate().plan(command, productSnapshot, existingOpt);

    Order order = null;
    //orderTxnRepository.create(plan.getTxnCommand());

    return CreateOrderResult.from(order);
  }

  @Override
  public CancelOrderResult cancel(CancelOrderCommand command) {
    // 1) 사용자 검증
    userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    // 2) 주문 조회(존재성 책임은 여기)
    Order order = orderQueryService.findByIdAndSub(command.getId(), command.getOrderedSub());

    // 3) 정책: 파라미터/상태/사유 검증 + txn spec 조립
    CancelOrderPlan plan = policies.getCancel().plan(command, order);

    // 4) 트랜잭션 실행
    Order cancelled = orderCommandService.cancelSync(plan.getTxnCommand());

    // 5) 응답
    return CancelOrderResult.from(cancelled);
  }

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageCommand command) {

    userOutboundPort.validateSellerOrThrow(command.getSub());

    PageResult<Order> myProductOrderPageResult
        = orderService.getMyProductOrderPage(
        command.getSub(), command.getStatus(), command.getPageRequest());

    return myProductOrderPageResult.mapItems(
        GetMyProductOrderResult::toGetMyProductOrderResult);
  }

  @Override
  public UpdateOrderResult update(UpdateOrderCommand command) {
    userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    Order order = orderService.findValidOrder(
        command.getId(), command.getIdempotencyKey(), command.getOrderedSub());

    ProductSnapshot productSnapshot
        = productOutboundPort.findOnSaleSnapshotById(order.getProductId());

    UpdateOrderPlan plan
        = policies.getUpdate().plan(command, order, productSnapshot);

    UpdateTxnResult result = null;
    // orderTxnRepository.update(plan.getTxnCommand());

    return UpdateOrderResult.from(result);
  }
}
