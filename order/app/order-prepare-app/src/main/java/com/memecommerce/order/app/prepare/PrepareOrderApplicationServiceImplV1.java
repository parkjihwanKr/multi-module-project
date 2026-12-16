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
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.port.export.snapshot.PromotionPaymentSnapshot;
import com.memecommerce.reservation.port.export.service.ReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.service.ReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderApplicationServiceImplV1 implements PrepareOrderApplicationServiceV1 {
  private final PrepareOrderPolicyImplV1 policy;
  private final PrepareOrderServiceV1 service;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceCatalogQueryOutboundPortV1 commerceCatalogQueryOutboundPort;
  private final Supplier<PromotionQueryOutboundPortV1> promotionQueryOutboundPortSupplier;
  private final Supplier<InventoryQueryOutboundPortV1> inventoryQueryOutboundPortSupplier;
  private final Supplier<InventoryCommandOutboundPortV1> inventoryCommandOutboundPortSupplier;
  private final Supplier<ReservationQueryOutboundPortV1> reservationQueryOutboundPortSupplier;
  private final Supplier<ReservationCommandOutboundPortV1> reservationCommandOutboundPortSupplier;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    try {
      return prepareOrder(request);
    } catch (com.memecommerce.common.error.exception.BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 준비에 실패했습니다.", exception);
    }
  }

  private PrepareOrderResponse prepareOrder(PrepareOrderRequest request) {
    if (request.getTargetItemColor() != null) {
      PrepareOrderLineResponse response =
          prepareLine(
              PrepareOrderLineRequest.of(
                  request.getOrderedSub(),
                  request.getIdempotencyKey(),
                  List.of(
                      PrepareOrderLineRequest.Item.of(
                          request.getTargetId(),
                          request.getTargetType(),
                          request.getQuantity(),
                          request.getRequestedUnitPrice(),
                          null,
                          request.getTargetItemColor(),
                          request.getTargetItemSize())),
                  request.getUseProfileShippingInfo(),
                  request.getRecipientName(),
                  request.getRecipientPhoneNumber(),
                  request.getRecipientAddress(),
                  request.getShippingMemo()));
      return PrepareOrderResponse.of(
          response.getOrderId(),
          "ORDER",
          response.getIdempotencyKey(),
          request.getTargetId(),
          request.getQuantity(),
          new BigDecimal(response.getTotalPrice()),
          response.getStatus(),
          "CREATED",
          false,
          null);
    }
    ItemTargetSnapshot itemTargetSnapshot = resolveItemTargetSnapshot(request);
    UserSnapshot userSnapshot = resolveUserSnapshot(request, itemTargetSnapshot);

    Optional<Order> existingOrderOpt =
        service.findPendingOrderByTargetIdAndOrderedSub(
            request.getTargetId(), request.getOrderedSub());

    PrepareOrderPlan plan =
        policy.plan(request, itemTargetSnapshot, existingOrderOpt, userSnapshot);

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

  @Override
  public PrepareOrderLineResponse prepareLine(PrepareOrderLineRequest request) {
    try {
      return prepareLineOrder(request);
    } catch (com.memecommerce.common.error.exception.BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 준비에 실패했습니다.", exception);
    }
  }

  private PrepareOrderLineResponse prepareLineOrder(PrepareOrderLineRequest request) {
    // 1) 대량 주문 아이템을 병합
    List<PrepareOrderLineRequest.Item> items = policy.mergeLineItems(request);

    // 2) 새로운 주문 아이디 조합
    String orderId = policy.lineOrderId(request);

    // 3) 존재하는 주문 조회
    Optional<Order> existing = service.getPreparedOrder(orderId);
    if (existing.isPresent()) {
      Order saved = existing.get();
      policy.validateLineRetry(request, items, saved);
      return lineResponse(saved);
    }

    // 4) Catalog 조회 및 주문 정책 검증
    List<ItemTargetSnapshot> snapshots =
        items.stream().map(this::resolveLineItemTargetSnapshot).toList();
    UserSnapshot profile =
        policy.requiresProfileShippingInfo(request, snapshots)
            ? userQueryOutboundPort.getUserSnapshot(request.getOrderedSub())
            : null;
    var command = policy.planLineCommand(request, orderId, items, snapshots, profile);
    return lineResponse(service.prepareLines(command));
  }

  private PrepareOrderLineResponse lineResponse(Order saved) {
    return PrepareOrderLineResponse.of(
        saved.getId(),
        saved.getIdempotencyKey(),
        saved.getTotalPrice(),
        saved.getStatus().getCode(),
        saved.getLines().stream()
            .map(
                line ->
                    PrepareOrderLineResponse.Item.builder()
                        .targetType(line.getTargetType().getCode())
                        .targetId(line.getTargetId())
                        .quantity(line.getQuantity())
                        .targetItemColor(line.getTargetItemColor())
                        .targetItemSize(line.getTargetItemSize())
                        .unitPrice(line.getUnitPrice().toPlainString())
                        .totalPrice(line.getTotalPrice().toPlainString())
                        .build())
            .toList());
  }

  private static ItemTargetSnapshot fromCatalogSnapshot(
      com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot snapshot) {
    return ItemTargetSnapshot.builder()
        .targetId(snapshot.getTargetId())
        .targetType(com.memecommerce.order.domain.entity.OrderType.findByCodeOrName(snapshot.getTargetType())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND)))
        .price(snapshot.getPrice()).name(snapshot.getName()).description(snapshot.getDescription())
        .coverImageKey(snapshot.getThumbnailImageKey()).ownerSub(snapshot.getOwnerSub())
        .status(snapshot.getStatus()).build();
  }

  private ItemTargetSnapshot resolveLineItemTargetSnapshot(PrepareOrderLineRequest.Item item) {
    return fromCatalogSnapshot(
        commerceCatalogQueryOutboundPort.getSnapshotByTarget(
            GetCommerceCatalogQuery.of(item.getTargetId(), item.getTargetType())));
  }

  private ItemTargetSnapshot resolveItemTargetSnapshot(PrepareOrderRequest request) {
    if (policy.isPromotionRegistration(request)) {
      return resolvePromotionPaymentSnapshot(request);
    }
    ItemTargetSnapshot itemTargetSnapshot =
        fromCatalogSnapshot(
            commerceCatalogQueryOutboundPort.getSnapshotByTarget(
                GetCommerceCatalogQuery.of(request.getTargetId(), request.getTargetType())));

    return itemTargetSnapshot.withOwnerNickname(
        userQueryOutboundPort.getNickname(itemTargetSnapshot.getOwnerSub()));
  }

  private ItemTargetSnapshot resolvePromotionPaymentSnapshot(PrepareOrderRequest request) {
    PromotionPaymentSnapshot promotion =
        promotionQueryOutboundPortSupplier
            .get()
            .getPaymentSnapshot(request.getTargetId())
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    policy.validatePromotionPayment(request, promotion);
    return ItemTargetSnapshot.fromPromotionPaymentSnapshot(promotion)
        .withOwnerNickname(userQueryOutboundPort.getNickname(promotion.ownerSub()));
  }

  private UserSnapshot resolveUserSnapshot(
      PrepareOrderRequest request, ItemTargetSnapshot itemTargetSnapshot) {
    if (policy.requiresProfileShippingInfo(request, itemTargetSnapshot)) {
      return userQueryOutboundPort.getUserSnapshot(request.getOrderedSub());
    }

    return null;
  }

  private InventorySnapshot applyInventoryReservation(PrepareOrderPlan plan) {
    if (plan.getInventoryAction() == InventoryAction.NONE || plan.getInventoryDelta() == 0L) {
      return null;
    }

    String productId = plan.getOrderCommand().getTargetId();
    long expectedVer = currentInventoryVersion(productId);
    if (plan.getInventoryAction() == InventoryAction.RESERVE) {
      return inventoryCommandOutboundPortSupplier
          .get()
          .reserve(ReserveInventoryCommand.of(productId, plan.getInventoryDelta(), expectedVer));
    }
    return inventoryCommandOutboundPortSupplier
        .get()
        .release(ReleaseInventoryCommand.of(productId, plan.getInventoryDelta(), expectedVer));
  }

  private ReservationSnapshot applyReservationChange(PrepareOrderPlan plan) {
    if (plan.getReservationCommand() == null) return null;

    if (plan.getPrepareMode() == PrepareOrderPlan.PrepareMode.REUSE) {
      return reservationQueryOutboundPortSupplier
          .get()
          .findSnapshotById(plan.getReservationCommand().getCurrentOrderId());
    }

    return reservationCommandOutboundPortSupplier
        .get()
        .hold(
            HoldReservationCommand.of(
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

    reservationCommandOutboundPortSupplier
        .get()
        .release(
            ReleaseReservationCommand.of(
                plan.getReservationCommand().getPrevOrderId(),
                plan.getReservationCommand().getIdempotencyKey()));
  }

  private void compensateReservationChange(
      ReservationSnapshot changedReservation, RuntimeException failure) {
    if (changedReservation == null) return;
    try {
      reservationCommandOutboundPortSupplier
          .get()
          .release(
              ReleaseReservationCommand.of(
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
        inventoryCommandOutboundPortSupplier
            .get()
            .release(
                ReleaseInventoryCommand.of(
                    changedInventory.getProductId(), plan.getInventoryDelta(), expectedVer));
      } else {
        inventoryCommandOutboundPortSupplier
            .get()
            .reserve(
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
