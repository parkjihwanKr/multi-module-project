package com.memecommerce.order.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.app.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.support.ItemTargetSnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.response.PrepareOrderResponse;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderApplicationServiceImplV1 implements PrepareOrderApplicationServiceV1 {
  private final OrderPolicies policies;
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderCommandServiceV1 orderCommandService;
  private final OrderCompensateApplicationServiceImplV1 compensateApplicationService;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    // 1) 프로필 배송지 사용 여부에 따라 사용자 스냅샷을 조회하거나 사용자 존재 여부만 검증한다.
    UserSnapshot userSnapshot = null;
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      userSnapshot = userOutboundPort.getUserSnapshot(request.getOrderedSub());
    } else {
      userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    }

    // 2) 주문 대상의 현재 상태를 조회하고, 주문 준비가 가능한 대상인지 판단할 스냅샷으로 변환한다.
    ItemTargetSnapshot itemTargetSnapshot
        = getTargetSnapshot(request.getTargetId(), request.getTargetType());

    // 3) 동일 사용자/동일 대상 기준으로 아직 확정되지 않은 주문이 존재하는지 확인한다.
    Optional<Order> existingOrderOpt =
        orderQueryService.findPendingOrderByProductIdAndOrderedSub(
            request.getTargetId(), request.getOrderedSub());

    // 4) 기존 주문 재사용 여부, 재고 예약 필요 여부, 주문 저장 명령을 정책 계층에서 결정한다.
    PrepareOrderPlan plan =
        policies.planPrepare(request, itemTargetSnapshot, existingOrderOpt, userSnapshot);

    // 5) 주문 준비 과정 중 실패가 발생할 경우 보상 처리에 필요한 반영 상태를 추적한다.
    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = itemTargetSnapshot.getTargetId();
    InventoryReservationSnapshot inventoryReservationSnapshot = null;

    try {
      // 6) 기존 주문을 재사용하는 경우, 기존 재고 예약의 TTL을 다시 사용할 수 있는지 먼저 검증한다.
      if (itemTargetSnapshot.requiresInventoryReservation()
          && plan.getPrepareMode().name().equals("REUSE")) {
        inventoryReservationCommandOutboundPort.assertReusableTtl(
            productId, plan.getOrderCommand().getCurrentOrderId());
      }

      // 7) 재고 예약 명령이 존재하면 실제 재고 차감 전에 reservation hold를 생성하거나 갱신한다.
      if (plan.getReservationCommand() != null) {
        inventoryReservationSnapshot =
            inventoryReservationCommandOutboundPort.hold(
                plan.getReservationCommand(), plan.getPrepareMode().name());
        holdDone = true;
      }

      // 8) 정책에서 계산된 reserved 재고 증감분을 inventory 저장소에 반영한다.
      if (plan.getInventoryAction() != InventoryAction.NONE) {
        applyInventoryDelta(productId, plan.getInventoryAction(), plan.getInventoryDelta());
        inventoryApplied = true;
        appliedDelta = plan.getInventoryDelta();
      }

      // 9) reservation / inventory 반영이 끝난 뒤 주문 본문을 저장해 prepare 단계를 완료한다.
      Order order = orderCommandService.prepare(plan.getOrderCommand());

      // 10) 재고 예약이 생성된 주문이면 클라이언트가 만료 시점을 알 수 있도록 TTL을 응답에 포함한다.
      Long ttl =
          inventoryReservationSnapshot == null ? null : inventoryReservationSnapshot.getTtl();
      return PrepareOrderResponse.from(order, plan.getPrepareMode(), plan.isDuplicated(), ttl);

    } catch (Exception e) {
      // 11) 중간 단계 실패 시, 이미 반영된 reservation hold / reserved 재고 변경분을 기준으로 보상 처리한다.
      if (itemTargetSnapshot.requiresInventoryReservation()) {
        compensateApplicationService.compensatePrepareFailure(
            plan, request, productId, holdDone, inventoryApplied, appliedDelta);
      }
      throw e;
    }
  }

  private void applyInventoryDelta(String productId, InventoryAction inventoryAction, long delta) {
    if (delta == 0L) return;

    // reserved 재고를 증가시켜 결제 전 임시 확보 수량을 반영한다.
    if (inventoryAction == InventoryAction.INCREASE_RESERVED) {
      inventoryCommandOutboundPort.reserved(ReserveInventoryCommand.of(productId, delta));
      return;
    }

    // reserved 재고를 감소시켜 기존 주문 재사용 또는 수량 변경에 따른 차이를 되돌린다.
    if (inventoryAction == InventoryAction.DECREASE_RESERVED) {
      inventoryCommandOutboundPort.release(productId, delta);
    }
  }

  private ItemTargetSnapshot getTargetSnapshot(String targetId, OrderType type) {
    switch (type) {
      case PRODUCT -> {
        return ItemTargetSnapshot.productSnapshot(
            productQueryOutboundPort.getSnapshotById(targetId));
      }
      case EMOJI -> {
        return ItemTargetSnapshot.emojiPackSnapshot(
            emojiQueryOutboundPort.getSnapshotById(targetId));
      }
      case MEME_EMOJI -> {
        return ItemTargetSnapshot.memeEmojiPackSnapshot(
            memeEmojiQueryOutboundPort.getSnapshotById(targetId));
      }
      default -> throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
  }
}
