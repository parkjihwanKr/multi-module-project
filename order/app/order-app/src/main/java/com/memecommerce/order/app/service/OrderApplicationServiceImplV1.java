package com.memecommerce.order.app.service;

import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.dto.PrepareOrderPortResult;
import com.memecommerce.order.port.app.OrderApplicationServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.reservation.port.view.ReservationSnapshotView;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@Deprecated(since = "2026-01-24", forRemoval = true)
@RequiredArgsConstructor
public class OrderApplicationServiceImplV1 implements OrderApplicationServiceV1 {
  private final OrderServiceV1 orderService;
  private final UserServiceV1 userService;
  private final ProductServiceV1 productService;
  private final InventoryServiceV1 inventoryService;
  private final InventoryReservationServiceV1 inventoryReservationService;

  @Override
  public PrepareOrderResponse prepareOrder(PrepareOrderRequest request) {
    // 1) 사용자 검증
    userService.validateUserOrThrow(request.getOrderedSub());

    // 2) 해당하는 상품 존재하는지?
    ProductSnapshot productSnapshotView
        = productService.findOnSaleById(request.getProductId());

    // 3) 주문 중복 여부 확인
    OrderSpec.Prepare prepareSpec = null;
    // = PrepareOrderrequest.toPrepareSpec(request, productSnapshotView);
    PrepareOrderPortResult orderPortResult = orderService.prepare(prepareSpec);

    // 4) 준비 로직의 검증이 끝난 뒤, 해당 재고락을 허용
    // TODO : 아직 미구현 -> 다른 도메인 포트를 이용하는 것은 원시타입으로 전달할지? / 객체를 전달할지 고민
    ReservationSnapshotView reservationSnapshot
        = inventoryReservationService.hold(
            orderPortResult.getId(), orderPortResult.getProductId(),
        orderPortResult.getQuantity(), orderPortResult.getOrderedSub(),
        orderPortResult.getIdempotencyKey(), Duration.ofMinutes(15L));

    // 5) 재고 감소
    InventorySnapshot inventorySnapshot
        = inventoryService.decreaseStock(request.getProductId(), request.getQuantity());

    // 6) 응답 반환 -> 복합적 필드 요소가 필요하기에 새로운 객체 전달
    return null;
  }

  @Override
  public Order create(CreateOrderCommand command){
    // 1) 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 해당하는 상품 존재하는지?
    ProductSnapshot productSnapshotView
        = productService.findOnSaleById(command.getProductId());

    // 3) 해당 주문에 대한 재고락 해제
    inventoryReservationService.consume(
        command.getId(), productSnapshotView.getId(), command.getQuantity(),
        command.getOrderedSub(), command.getIdempotencyKey());

    // 4) 해당 주문 생성
    OrderSpec.Create createSpec = CreateOrderCommand.toCreateSpec(command);
    return orderService.createOne(createSpec);
  }

  @Override
  public Order cancel(CancelOrderRequest request) {
    // 1) 사용자 검증
    userService.validateUserOrThrow(request.getOrderedSub());

    // 2) 해당하는 상품 존재하는지?
    ProductSnapshot productSnapshotView
        = productService.findSnapshotById(request.getProductId());

    // 3) 해당 주문 취소
    OrderSpec.Cancel cancelSpec = null; //  = CancelOrderrequest.toCancelSpec(request);
    Order order = orderService.cancelOne(cancelSpec);

    // 4) 이에 따른 보상 로직
    // inventoryService.increaseStock(cancelSpec.getProductId(), cancelSpec.getQuantity());
    inventoryReservationService.release(
        null, null, 0L, null,
        null, null);
    return order;
  }
}
