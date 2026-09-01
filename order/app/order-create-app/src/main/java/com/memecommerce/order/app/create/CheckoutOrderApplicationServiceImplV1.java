package com.memecommerce.order.app.create;

import com.memecommerce.cart.port.export.service.CartQueryOutboundPortV1;
import com.memecommerce.cart.port.export.snapshot.CartSnapshot;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import com.memecommerce.inventory.port.event.export.command.PrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.order.app.create.policy.CheckoutOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.response.CheckoutOrderItem;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.create.usecase.command.CheckOutOrderItemCommand;
import com.memecommerce.order.port.create.usecase.command.CheckoutRecipient;
import com.memecommerce.order.port.create.usecase.command.CheckoutReservationIds;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CheckoutOrderApplicationServiceImplV1 implements CheckoutOrderApplicationServiceV1 {
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);
  private static final String INVENTORY_ACTION_INCREASE_RESERVED = "INCREASE_RESERVED";

  private final PrepareOrderServiceV1 prepareOrderService;
  private final OrderCompensateApplicationServiceV1 compensateApplicationService;
  private final CheckoutOrderPolicyImplV1 policy;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CartQueryOutboundPortV1 cartQueryOutboundPort;
  private final InventoryOutboxOutboundPortV1 inventoryEventOutboundPort;
  private final InventoryReservationEventOutboundPortV1 reservationEventOutboundPort;

  @Override
  public CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request) {
    UserSnapshot userSnapshot = getUserSnapshotIfNeeded(request);

    List<CartSnapshot> cartSnapshots =
        cartQueryOutboundPort.getSnapshot(
            GetCartQuery.of(request.getCartItemIds(), request.getOrderedSub()));

    CheckoutRecipient recipient =
        policy.validateCheckout(request, userSnapshot, cartSnapshots);

    List<CheckoutOrderItem> checkoutItems =
        cartSnapshots.stream()
            .sorted(Comparator.comparing(CartSnapshot::getCreatedAt))
            .map(this::toCheckoutItem)
            .toList();

    BigDecimal totalAmount =
        checkoutItems.stream()
            .map(CheckoutOrderItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    long totalQuantity =
        checkoutItems.stream()
            .mapToLong(CheckoutOrderItem::getQuantity)
            .sum();

    String orderId = generateId();
    String idempotencyKey =
        OrderAssert.normalizePrepareIdempotencyKey(request.getIdempotencyKey());
    CheckoutOrderItem firstItem = checkoutItems.get(0);

    try {
      Order order =
          prepareOrderService.prepare(
              DraftPrepareCommand.of(
                  orderId,
                  orderId,
                  idempotencyKey,
                  request.getOrderedSub(),
                  orderTypeOf(firstItem.getTargetType()),
                  firstItem.getTargetId(),
                  firstItem.getUnitPrice().longValueExact(),
                  totalAmount.longValueExact(),
                  totalQuantity,
                  firstItem.getItemName(),
                  null,
                  null,
                  null,
                  null,
                  recipient.getRecipientName(),
                  recipient.getRecipientAddress(),
                  recipient.getRecipientPhoneNumber(),
                  recipient.getShippingMemo()));

      publishProductPrepareEvents(orderId, request.getOrderedSub(), idempotencyKey, checkoutItems);

      return CreateOrderFromCartResponse.of(
          order.getId(),
          order.getIdempotencyKey(),
          totalAmount,
          orderName(checkoutItems),
          order.getStatus().getCode(),
          null,
          checkoutItems.stream()
              .map(CheckoutOrderItem::toResponseItem)
              .toList());
    } catch (Exception failure) {
      try {
        compensateApplicationService.compensateCartCheckoutFailure(
            CompensateCartCheckoutFailureCommand.of(
                orderId,
                idempotencyKey,
                request.getOrderedSub(),
                toCheckoutItemCommands(checkoutItems)));
      } catch (Exception compensateFailure) {
        failure.addSuppressed(compensateFailure);
      }

      throw failure;
    }
  }

  private UserSnapshot getUserSnapshotIfNeeded(CreateOrderFromCartRequest request) {
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo())) {
      return userQueryOutboundPort.getUserSnapshot(request.getOrderedSub());
    }

    userQueryOutboundPort.validateUserOrThrow(request.getOrderedSub());
    return null;
  }

  private void publishProductPrepareEvents(
      String orderId, String orderedSub, String idempotencyKey, List<CheckoutOrderItem> items) {
    for (CheckoutOrderItem item : items) {
      if (orderTypeOf(item.getTargetType()) != OrderType.PRODUCT) {
        continue;
      }

      reservationEventOutboundPort.hold(
          HoldInventoryReservationEventCommand.of(
              reservationId(item.getTargetId(), orderId),
              item.getTargetId(),
              item.getQuantity(),
              HOLD_TTL,
              orderedSub,
              idempotencyKey));

      inventoryEventOutboundPort.prepare(
          PrepareInventoryEventCommand.of(
              orderId,
              item.getTargetId(),
              orderedSub,
              idempotencyKey,
              item.getQuantity(),
              INVENTORY_ACTION_INCREASE_RESERVED,
              item.getQuantity()));
    }
  }

  private CheckoutOrderItem toCheckoutItem(CartSnapshot cartSnapshot) {
    BigDecimal unitPrice = parseBigDecimal(cartSnapshot.getUnitPrice());
    BigDecimal snapshotTotalPrice = parseBigDecimal(cartSnapshot.getTotalPrice());
    BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(cartSnapshot.getQuantity()));

    if (snapshotTotalPrice == null || totalPrice.compareTo(snapshotTotalPrice) != 0) {
      throw new IllegalArgumentException("가격이 일치하지 않습니다.");
    }

    return CheckoutOrderItem.of(
        cartSnapshot.getId(),
        orderTypeOf(cartSnapshot.getItemType()).getCode(),
        cartSnapshot.getItemId(),
        cartSnapshot.getTitle(),
        cartSnapshot.getQuantity(),
        unitPrice,
        totalPrice);
  }

  private List<CheckOutOrderItemCommand> toCheckoutItemCommands(
      List<CheckoutOrderItem> checkoutItems) {
    return checkoutItems.stream()
        .map(this::toCheckoutItemCommand)
        .toList();
  }

  private CheckOutOrderItemCommand toCheckoutItemCommand(CheckoutOrderItem item) {
    return CheckOutOrderItemCommand.of(
        item.getCartItemId(),
        item.getTargetType(),
        item.getTargetId(),
        item.getItemName(),
        item.getQuantity(),
        item.getUnitPrice(),
        item.getTotalPrice());
  }

  private static OrderType orderTypeOf(String rawType) {
    if (rawType == null || rawType.isBlank()) {
      return OrderType.PRODUCT;
    }

    String normalized = rawType.trim().replace('-', '_').toUpperCase(Locale.ROOT);
    return OrderType.findByCodeOrName(normalized)
        .orElseThrow(() -> new IllegalArgumentException("지원하지 않는 장바구니 아이템 타입입니다."));
  }

  private static String reservationId(String targetId, String orderId) {
    return CheckoutReservationIds.orderProduct(targetId, orderId);
  }

  private static String orderName(List<CheckoutOrderItem> items) {
    if (items.size() == 1) {
      return items.get(0).getItemName();
    }

    return items.get(0).getItemName() + " 외 " + (items.size() - 1) + "건";
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }

  private static BigDecimal parseBigDecimal(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("가격 정보가 비어 있습니다.");
    }

    try {
      return new BigDecimal(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("가격 형식이 올바르지 않습니다.");
    }
  }
}
