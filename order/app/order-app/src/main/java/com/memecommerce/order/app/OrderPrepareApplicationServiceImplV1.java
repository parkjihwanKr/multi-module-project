package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.policy.prepare.PrepareOrderPolicyV1;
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
    // 1) 프로필 배송지 사용 여부에 따라 사용자 정보를 조회하거나 사용자 유효성만 검증한다.
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    } else {
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    }

    // 2) 주문 대상 상품이 현재 판매 가능한 상태인지 확인한다.
    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    // 3) 같은 사용자/상품 기준의 pending 주문이 있는지 조회한다.
    Optional<Order> existingOrderOpt =
        orderQueryService.findPendingOrderByProductIdAndOrderedSub(
            request.getProductId(), request.getOrderedSub());

    PrepareOrderPlan plan =
        prepareOrderPolicy.plan(request, productSnapshot, existingOrderOpt, userSnapshot);

    // 4) 중간 실패 시 보상 처리할 수 있도록 각 단계의 반영 여부를 추적한다.
    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = request.getProductId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      // REUSE 모드에서는 기존 reservation hold 의 TTL 재사용 가능 여부를 먼저 검증한다.
      if (plan.getPrepareMode().name().equals("REUSE")) {
        inventoryReservationCommandOutboundPort.assertReusableTtl(
            productId, plan.getOrderCommand().getCurrentOrderId());
      }

      // reservation plan 이 있으면 재고 hold 를 먼저 생성하거나 갱신한다.
      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot =
            inventoryReservationCommandOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      // plan 이 요구하는 만큼 reserved 재고를 증가/감소시켜 inventory 상태를 맞춘다.
      if (plan.getInventoryAction() != InventoryAction.NONE) {
        applyInventoryDelta(productId, plan.getInventoryAction(), plan.getInventoryDelta());
        inventoryApplied = true;
        appliedDelta = plan.getInventoryDelta();
      }

      // hold 및 inventory 반영이 끝나면 주문 본문을 저장해 prepare 를 완료한다.
      Order order = orderCommandService.prepare(plan.getOrderCommand());

      // hold 결과가 있으면 TTL 을 응답에 포함해 클라이언트가 만료 시점을 알 수 있게 한다.
      Long ttl =
          inventoryReservationSnapshot == null ? null : inventoryReservationSnapshot.getTtl();
      return PrepareOrderResponse.from(order, plan.getPrepareMode(), plan.isDuplicated(), ttl);

    } catch (Exception e) {
      // 중간 단계에서 실패하면 지금까지 반영된 hold / inventory 변경분을 기준으로 보상 처리한다.
      compensateApplicationService.compensatePrepareFailure(
          plan, request, productId, holdDone, inventoryApplied, appliedDelta);
      throw e;
    }
  }

  private void applyInventoryDelta(String productId, InventoryAction inventoryAction, long delta) {
    if (delta == 0L) return;

    if (inventoryAction == InventoryAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(ReserveInventoryCommand.of(productId, delta));
      return;
    }

    if (inventoryAction == InventoryAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
    }
  }
}
