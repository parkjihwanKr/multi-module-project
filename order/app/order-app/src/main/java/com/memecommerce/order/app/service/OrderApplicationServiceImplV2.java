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
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.service.OrderOutboxProcessorApplicationServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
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
import com.memecommerce.order.port.usecase.outbox.command.OutboxConsumeCommand;
import com.memecommerce.order.port.usecase.outbox.command.OutboxStreamCommand;
import com.memecommerce.order.port.usecase.txn.result.CancelTxnResult;
import com.memecommerce.order.port.usecase.txn.result.CreateTxnResult;
import com.memecommerce.order.port.usecase.txn.result.PrepareTxnResult;
import com.memecommerce.order.port.usecase.txn.result.UpdateTxnResult;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  // 영역 내의 서비스
  private final OrderPolicies policies;
  private final OrderServiceV1 orderService;
  private final OrderTxnRepositoryV1 orderTxnRepository;
  private final OrderOutboxProcessorApplicationServiceV1 orderOutboxProcessorService;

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
        orderService.findPrepareByProductIdAndSub(command.getProductId(), command.getOrderedSub());

    // 4) plan
    PrepareOrderPlan plan =
        policies.getPrepare().plan(command, productSnapshot, existingOpt, userSnapshot);

    boolean holdDone = false;
    boolean inventoryApplied = false;
    long appliedDelta = 0L;
    String productId = command.getProductId();

    try {
      // 1) reservation hold
      if (plan.getReservationCommand() != null) {
        inventoryReservationOutboundPort.hold(
            plan.getReservationCommand(),
            plan.getPrepareMode().name()
        );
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
      PrepareTxnResult orderTxnResult =
          orderTxnRepository.prepare(plan.getOrderCommand());

      return PrepareOrderResult.from(orderTxnResult, plan.isDuplicated());

    } catch (Exception e) {
      // 보상 로직
      boolean invRollbackFailed = false;
      boolean holdRollbackFailed = false;

      // (A) inventory rollback
      if (inventoryApplied && appliedDelta != 0L) {
        try {
          inventoryOutboundPort.applyReservedDelta(productId, -appliedDelta);
        } catch (Exception ignore) {
          invRollbackFailed = true;
        }
      }

      // reservation rollback
      if (holdDone) {
        try {
          inventoryReservationOutboundPort.release(plan.getReservationCommand());
        } catch (Exception ignore) {
          holdRollbackFailed = true;
        }
      }

      // 핵심 추가: best-effort 보상이 “하나라도 실패”하면 outbox put
      if (invRollbackFailed || holdRollbackFailed) {
        orderOutboxProcessorService.requestPrepareCompensate(
            plan.getOrderCommand(),
            plan.getReservationCommand().getReserveQty(),
            plan.getPrepareMode(),
            productId,
            appliedDelta,
            holdDone,
            inventoryApplied,
            invRollbackFailed,
            holdRollbackFailed
        );
      }

      throw e;
    }
  }

  @Deprecated
  @Override
  public CreateOrderResult create(CreateOrderCommand command){
    userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    ProductSnapshot productSnapshot
        = productOutboundPort.findOnSaleSnapshotById(command.getProductId());

    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getId());

    CreateOrderPlan plan = policies.getCreate().plan(command, productSnapshot, existingOpt);

    CreateTxnResult result = null;
    //orderTxnRepository.create(plan.getTxnCommand());

    return CreateOrderResult.from(result);
  }

  @Override
  public CancelOrderResult cancel(CancelOrderCommand command) {
    userOutboundPort.validateUserOrThrow(command.getOrderedSub());

    Order preparedOrder = orderService.findByIdAndSub(command.getId(), command.getOrderedSub());

    CancelOrderPlan plan = policies.getCancel().plan(command, preparedOrder);

    CancelTxnResult result = null;
    //orderTxnRepository.cancelSync(plan.getTxnCommand());

    return CancelOrderResult.from(result);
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
