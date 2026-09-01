package com.memecommerce.order.app.prepare;

import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan;
import com.memecommerce.order.app.prepare.plan.PrepareOrderPlan.InventoryAction;
import com.memecommerce.order.app.prepare.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.reservation.port.export.service.ReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.service.ReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderApplicationServiceImplV1 implements PrepareOrderApplicationServiceV1 {
  private final PrepareOrderPolicyImplV1 policy;
  private final PrepareOrderServiceV1 service;
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final CommerceCatalogQueryOutboundPortV1 commerceCatalogQueryOutboundPort;
  private final Supplier<InventoryQueryOutboundPortV1> inventoryQueryOutboundPortSupplier;
  private final Supplier<InventoryCommandOutboundPortV1> inventoryCommandOutboundPortSupplier;
  private final Supplier<ReservationQueryOutboundPortV1> reservationQueryOutboundPortSupplier;
  private final Supplier<ReservationCommandOutboundPortV1> reservationCommandOutboundPortSupplier;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    ItemTargetSnapshot itemTargetSnapshot = resolveItemTargetSnapshot(request);
    UserSnapshot userSnapshot = resolveUserSnapshot(request, itemTargetSnapshot);

    Optional<Order> existingOrderOpt =
        service.findPendingOrderByTargetIdAndOrderedSub(
            request.getTargetId(), request.getOrderedSub());

    PrepareOrderPlan plan = policy.plan(
        request, itemTargetSnapshot, existingOrderOpt, userSnapshot);

    InventorySnapshot changedInventory = applyInventoryReservation(plan);
    ReservationSnapshot changedReservation;
    try {
      changedReservation = applyReservationChange(plan);
    } catch (RuntimeException failure) {
      compensateInventoryReservation(plan, changedInventory, failure);
      throw failure;
    }

    Order order;
    try {
      order = service.prepare(plan.getOrderCommand());
    } catch (RuntimeException failure) {
      compensateReservationChange(changedReservation, failure);
      compensateInventoryReservation(plan, changedInventory, failure);
      throw failure;
    }

    releasePreviousReservation(plan);

    return PrepareOrderResponse.of(
        order.getId(),
        order.getOrderType() == null ? null : order.getOrderType().getCode(),
        order.getIdempotencyKey(),
        order.getTargetId(),
        order.getQuantity(),
        order.getTotalPrice(),
        order.getStatus() == null ? null : order.getStatus().getCode(),
        plan.getPrepareMode() == null ? null : plan.getPrepareMode().name(),
        plan.isDuplicated(),
        null);
  }

  private ItemTargetSnapshot resolveItemTargetSnapshot(PrepareOrderRequest request) {
    ItemTargetSnapshot itemTargetSnapshot = ItemTargetSnapshot.fromCatalogSnapshot(
        commerceCatalogQueryOutboundPort.getSnapshotByTarget(
            GetCommerceCatalogQuery.of(request.getTargetId(), request.getTargetType())));

    return itemTargetSnapshot.withOwnerNickname(
        userOutboundPort.getNickname(itemTargetSnapshot.getOwnerSub()));
  }

  private UserSnapshot resolveUserSnapshot(
      PrepareOrderRequest request, ItemTargetSnapshot itemTargetSnapshot) {
    if (itemTargetSnapshot.requiresShippingInfo()
        && Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      return userOutboundPort.getUserSnapshot(request.getOrderedSub());
    }

    userOutboundPort.validateUserOrThrow(request.getOrderedSub());
    return null;
  }

  private InventorySnapshot applyInventoryReservation(PrepareOrderPlan plan) {
    if (plan.getInventoryAction() == InventoryAction.NONE || plan.getInventoryDelta() == 0L) {
      return null;
    }

    String productId = plan.getOrderCommand().getTargetId();
    long expectedVer = currentInventoryVersion(productId);
    if (plan.getInventoryAction() == InventoryAction.RESERVE) {
      return inventoryCommandOutboundPortSupplier.get().reserve(
          ReserveInventoryCommand.of(productId, plan.getInventoryDelta(), expectedVer));
    }
    return inventoryCommandOutboundPortSupplier.get().release(
        ReleaseInventoryCommand.of(productId, plan.getInventoryDelta(), expectedVer));
  }

  private ReservationSnapshot applyReservationChange(PrepareOrderPlan plan) {
    if (plan.getReservationCommand() == null) return null;

    if (plan.getPrepareMode() == PrepareOrderPlan.PrepareMode.REUSE) {
      return reservationQueryOutboundPortSupplier.get().findSnapshotById(
          plan.getReservationCommand().getCurrentOrderId());
    }

    return reservationCommandOutboundPortSupplier.get().hold(HoldReservationCommand.of(
        plan.getReservationCommand().getPrevOrderId(),
        plan.getReservationCommand().getCurrentOrderId(),
        plan.getReservationCommand().getProductId(),
        plan.getReservationCommand().getReserveQty(),
        plan.getReservationCommand().getTtl(),
        plan.getReservationCommand().getOrderedSub(),
        plan.getReservationCommand().getIdempotencyKey()));
  }

  private void releasePreviousReservation(PrepareOrderPlan plan) {
    if (plan.getReservationCommand() == null
        || plan.getPrepareMode() != PrepareOrderPlan.PrepareMode.OVERWRITE) return;

    reservationCommandOutboundPortSupplier.get().release(ReleaseReservationCommand.of(
        plan.getReservationCommand().getPrevOrderId(),
        plan.getReservationCommand().getIdempotencyKey()));
  }

  private void compensateReservationChange(
      ReservationSnapshot changedReservation, RuntimeException failure) {
    if (changedReservation == null) return;
    try {
      reservationCommandOutboundPortSupplier.get().release(ReleaseReservationCommand.of(
          changedReservation.getOrderId(), changedReservation.getIdempotencyKey()));
    } catch (RuntimeException compensationFailure) {
      failure.addSuppressed(compensationFailure);
    }
  }

  private void compensateInventoryReservation(
      PrepareOrderPlan plan, InventorySnapshot changedInventory, RuntimeException failure) {
    if (changedInventory == null) return;

    try {
      long expectedVer = changedInventory.getVer() == null ? 0L : changedInventory.getVer();
      if (plan.getInventoryAction() == InventoryAction.RESERVE) {
        inventoryCommandOutboundPortSupplier.get().release(
            ReleaseInventoryCommand.of(
                changedInventory.getProductId(), plan.getInventoryDelta(), expectedVer));
      } else {
        inventoryCommandOutboundPortSupplier.get().reserve(
            ReserveInventoryCommand.of(
                changedInventory.getProductId(), plan.getInventoryDelta(), expectedVer));
      }
    } catch (RuntimeException compensationFailure) {
      failure.addSuppressed(compensationFailure);
    }
  }

  private long currentInventoryVersion(String productId) {
    InventorySnapshot inventory = inventoryQueryOutboundPortSupplier.get().getById(productId);
    return inventory.getVer() == null ? 0L : inventory.getVer();
  }

}
