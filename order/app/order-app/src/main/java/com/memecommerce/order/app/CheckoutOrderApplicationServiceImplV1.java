package com.memecommerce.order.app;

import com.memecommerce.cart.port.export.CartQueryOutboundPortV1;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.contract.usecase.response.CheckoutOrderItem;
import com.memecommerce.order.port.usecase.checkout.CheckoutRecipient;
import com.memecommerce.order.port.usecase.checkout.CheckoutReservationIds;
import com.memecommerce.order.port.usecase.checkout.CheckOutOrderItemCommand;
import com.memecommerce.order.port.usecase.command.CompensateCartCheckoutFailureCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CheckoutOrderApplicationServiceImplV1 implements CheckoutOrderApplicationServiceV1 {
  private static final Duration HOLD_TTL = Duration.ofMinutes(15);
  private static final String PREPARE_MODE_CART_CHECKOUT = "CART_CHECKOUT";

  private final OrderCommandServiceV1 orderCommandService;
  private final OrderCompensateApplicationServiceV1 compensateApplicationService;
  private final OrderPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CartQueryOutboundPortV1 cartQueryOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 reservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;

  @Override
  public CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request) {
    // 1) 프로필 배송지 사용 여부에 따라 사용자 스냅샷 조회 또는 사용자 유효성 검증을 수행한다.
    UserSnapshot userSnapshot = getUserSnapshotIfNeeded(request);

    // 2) 요청된 장바구니 항목 ID 목록을 기준으로 Cart 스냅샷을 조회한다.
    List<CartSnapshot> cartSnapshots =
        cartQueryOutboundPort.getSnapshot(
            GetCartQuery.of(request.getCartItemIds(), request.getOrderedSub()));

    // 3) 사용자/배송지/장바구니 항목 기준으로 Checkout 가능 여부를 검증하고 수령자 정보를 확정한다.
    CheckoutRecipient recipient =
        policies.validateCheckout(request, userSnapshot, cartSnapshots);

    // 4) Cart 스냅샷을 생성순으로 정렬한 뒤, 최신 Product 가격 기준의 Checkout 상품 목록으로 변환한다.
    List<CheckoutOrderItem> checkoutItems =
        cartSnapshots.stream()
            .sorted(Comparator.comparing(CartSnapshot::getCreatedAt))
            .map(this::toCheckoutItem)
            .toList();

    // 5) Checkout 상품 목록 기준으로 주문 총 금액을 계산한다.
    BigDecimal totalAmount =
        checkoutItems.stream()
            .map(CheckoutOrderItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    // 6) Checkout 상품 목록 기준으로 주문 총 수량을 계산한다.
    long totalQuantity =
        checkoutItems.stream()
            .mapToLong(CheckoutOrderItem::getQuantity)
            .sum();

    // 7) Cart Checkout 주문 생성을 위한 주문 ID와 멱등키를 준비한다.
    String orderId = generateId();
    String idempotencyKey =
        OrderAssert.normalizePrepareIdempotencyKey(request.getIdempotencyKey());

    // 8) 여러 상품 예약 중 가장 빠른 예약 만료 시간을 응답하기 위해 최소 TTL을 추적한다.
    Long reservationTtl = null;

    try {
      // 9) Checkout 상품별로 재고 예약 HOLD를 생성하고 Inventory reserved 수량을 증가시킨다.
      for (CheckoutOrderItem item : checkoutItems) {
        InventoryReservationSnapshot reservation =
            reservationCommandOutboundPort.hold(
                HoldInventoryReservationCommand.of(
                    reservationId(item.getTargetId(), orderId),
                    reservationId(item.getTargetId(), orderId),
                    item.getTargetId(),
                    item.getQuantity(),
                    HOLD_TTL,
                    request.getOrderedSub(),
                    idempotencyKey),
                PREPARE_MODE_CART_CHECKOUT);

        // 10) 예약이 성공한 상품 수량만큼 Inventory의 reserved 수량을 반영한다.
        inventoryCommandOutboundPort.reserved(
            ReserveInventoryCommand.of(item.getTargetId(), item.getQuantity()));

        // 11) 상품별 예약 TTL 중 가장 빠른 만료 시간을 유지한다.
        reservationTtl = minTtl(reservationTtl, reservation.getTtl());
      }

      // 12) 대표 상품 정보를 기준으로 주문 본문에 저장할 상품 참조 값을 준비한다.
      CheckoutOrderItem firstItem = checkoutItems.get(0);

      // 13) Cart Checkout 기준으로 Order를 prepare 상태로 생성한다.
      Order order =
          orderCommandService.prepare(
              DraftPrepareCommand.of(
                  orderId,
                  orderId,
                  idempotencyKey,
                  request.getOrderedSub(),
                  firstItem.getTargetId(),
                  totalAmount.longValueExact(),
                  totalQuantity,
                  recipient.getRecipientName(),
                  recipient.getRecipientAddress(),
                  recipient.getRecipientPhoneNumber(),
                  recipient.getShippingMemo()));

      // 14) 생성된 주문과 Checkout 상품 목록을 기준으로 Cart 주문 생성 응답을 반환한다.
      return CreateOrderFromCartResponse.of(
          order.getId(),
          order.getIdempotencyKey(),
          totalAmount,
          orderName(checkoutItems),
          order.getStatus().getCode(),
          reservationTtl,
          checkoutItems.stream()
              .map(CheckoutOrderItem::toResponseItem)
              .toList());

    } catch (Exception failure) {
      // 15) Cart Checkout 중간 실패 시 생성된 예약/재고 반영분을 기준으로 보상 처리를 요청한다.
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

      // 16) 보상 요청 이후 원본 예외를 전파한다.
      throw failure;
    }
  }

  private UserSnapshot getUserSnapshotIfNeeded(CreateOrderFromCartRequest request) {
    // 1) 프로필 배송지 사용 요청이면 사용자 스냅샷을 조회해 배송지 정보를 사용할 수 있게 한다.
    if (Boolean.TRUE.equals(request.getUseProfileShippingInfo()))
      return userQueryOutboundPort.getUserSnapshot(request.getOrderedSub());

    // 2) 직접 배송지 입력이면 사용자 존재 여부만 검증한다.
    userQueryOutboundPort.validateUserOrThrow(request.getOrderedSub());
    return null;
  }

  private CheckoutOrderItem toCheckoutItem(CartSnapshot cartSnapshot) {
    // 1) Cart에 저장된 상품 ID 기준으로 현재 판매 가능한 Product 스냅샷을 조회한다.
    ProductSnapshot snapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(cartSnapshot.getItemId());

    // 2) 최신 Product 가격을 기준으로 Checkout 단가를 확정한다.
    BigDecimal unitPrice = ValidationAssert.requireNonNull("product.price", snapshot.getPrice());

    // 3) 최신 단가와 Cart 수량을 기준으로 상품별 결제 금액을 계산한다.
    BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(cartSnapshot.getQuantity()));

    // 4) 주문 준비에 사용할 Checkout 상품 객체로 변환한다.
    return CheckoutOrderItem.of(
        cartSnapshot.getId(),
        "PRODUCT",
        snapshot.getId(),
        snapshot.getName(),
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

  private static Long minTtl(Long current, Long candidate) {
    // 1) 신규 TTL이 없으면 기존 TTL을 유지한다.
    if (candidate == null) return current;

    // 2) 기존 TTL이 없으면 신규 TTL을 최초 예약 만료 시간으로 사용한다.
    if (current == null) return candidate;

    // 3) 여러 예약 중 가장 빠른 만료 시간을 반환한다.
    return Math.min(current, candidate);
  }

  private static String reservationId(String targetId, String orderId) {
    // 1) 주문-상품 단위로 중복되지 않는 재고 예약 ID를 생성한다.
    return CheckoutReservationIds.orderProduct(targetId, orderId);
  }

  private static String orderName(List<CheckoutOrderItem> items) {
    // 1) 단일 상품 주문이면 상품명을 그대로 주문명으로 사용한다.
    if (items.size() == 1) return items.get(0).getItemName();

    // 2) 다건 상품 주문이면 첫 상품명과 나머지 건수로 주문명을 구성한다.
    return items.get(0).getItemName() + " 외 " + (items.size() - 1) + "건";
  }

  private String generateId() {
    return UUID.randomUUID().toString();
  }
}
