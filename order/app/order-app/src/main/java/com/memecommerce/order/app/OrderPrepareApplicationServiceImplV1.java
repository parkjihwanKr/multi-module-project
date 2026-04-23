package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderPrepareApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderPrepareApplicationServiceImplV1 implements OrderPrepareApplicationServiceV1 {
  private final PrepareOrderPolicyV1 prepareOrderPolicy;
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final OrderCompensateApplicationServiceImplV1 compensateApplicationService;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    // 1) 사용자의 배송 정보 사용 여부 체크에 따른 처리
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    } else {
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    }

    // 2) 주문하기 전 상품이 판매 중인지 검증
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 주문 이미 생성한 기록이 있는지 조회
    Optional<Order> existingOrderOpt =
        orderQueryService.findPendingOrderByProductIdAndOrderedSub(
            request.getProductId(), request.getOrderedSub());

    PrepareOrderPlan plan =
        prepareOrderPolicy.plan(request, productSnapshot, existingOrderOpt, userSnapshot);

    // 5) 주문 초기 필드 선언
    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = request.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      if (plan.getPrepareMode().name().equals("REUSE")) {
        inventoryReservationCommandOutboundPort.assertReusableTtl(
            productId, plan.getOrderCommand().getCurrentOrderId());
      }

      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot =
            inventoryReservationCommandOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      if (plan.getInventoryAction() != InventoryAction.NONE) {
        applyInventoryDelta(productId, plan.getInventoryAction(), plan.getInventoryDelta());
        inventoryApplied = true;
        appliedDelta = plan.getInventoryDelta();
      }

      Order order = orderCommandService.prepare(plan.getOrderCommand());

      Long ttl =
          inventoryReservationSnapshot == null ? null : inventoryReservationSnapshot.getTtl();
      return PrepareOrderResponse.from(order, plan.getPrepareMode(), plan.isDuplicated(), ttl);

    } catch (Exception e) {
      compensateApplicationService.compensatePrepareFailure(
          plan, request, productId, holdDone, inventoryApplied, appliedDelta);
      throw e;
    }
  }

  private void applyInventoryDelta(String productId, InventoryAction inventoryAction, long delta) {
    if (delta == 0L) return;

    if (inventoryAction == InventoryAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(productId, delta);
      return;
    }

    if (inventoryAction == InventoryAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
    }
  }
}
