package com.memecommerce.order.app.service;

import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.order.app.usecase.CancelOrderCommand;
import com.memecommerce.order.app.usecase.CreateOrderCommand;
import com.memecommerce.order.app.usecase.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.PrepareOrderResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.PrepareTxnCommand;
import com.memecommerce.order.port.usecase.PrepareTxnResult;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2{
  private final OrderServiceV1 orderService;
  private final UserServiceV1 userService;
  private final ProductServiceV1 productService;
  private final InventoryServiceV1 inventoryService;
  private final InventoryReservationServiceV1 inventoryReservationService;

  private final OrderTxnRepositoryV1 orderTxnRepository;

  @Override
  public PrepareOrderResult prepareOrder(PrepareOrderCommand command) {
    // 1) 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) ProductSnapshot
    ProductSnapshot productSnapshot
        = productService.findSnapshotById(command.getProductId());

    // 3) 요청한 상품에 대한 중복 요청이 있었는지 확인
    Optional<Order> orderOpt
        = orderService.getOrderOpt(command.getProductId(), command.getOrderedSub());

    // 3-1) orderOpt.isPresent() 미존재
    PrepareTxnCommand txnCmd = null;
    if(!orderOpt.isPresent()) {
      txnCmd = PrepareOrderCommand.toPrepareTxnCommand(
          generateId(), generateKey(), command, productSnapshot.getId());
    } else {
      throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_OVERWRITE);
    }

    // 3-2) orderOpt.isPresent 존재 / 덮어쓰지 않기로함.
    // 3-3) orderOpt.isPresent 존재 / 새로운 주문 내역을 처리하기로 함.
    if(orderOpt.isPresent() && !command.isOverwriteExisting()){
      txnCmd = PrepareOrderCommand.toPrepareTxnCommand(
          orderOpt.get().getId(), orderOpt.get().getId(),
          command, productSnapshot.getId());
    } else if (orderOpt.isPresent() && command.isOverwriteExisting()) {
      txnCmd = PrepareOrderCommand.toPrepareTxnCommand(
          generateId(), generateKey(), command, productSnapshot.getId());
    }

    PrepareTxnResult prepareTxnResult = orderTxnRepository.prepare(txnCmd);
    return PrepareOrderResult.from(prepareTxnResult);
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
  public Order cancel(CancelOrderCommand command) {
    // 1) 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 해당하는 상품 존재하는지?
    ProductSnapshot productSnapshotView
        = productService.findSnapshotById(command.getProductId());

    // 3) 해당 주문 취소
    OrderSpec.Cancel cancelSpec = CancelOrderCommand.toCancelSpec(command);
    Order order = orderService.cancelOne(cancelSpec);

    // 4) 이에 따른 보상 로직
    inventoryService.increaseStock(cancelSpec.getProductId(), cancelSpec.getQuantity());
    inventoryReservationService.release(
        null, null, 0L, null,
        null, null);
    return order;
  }

  private String generateKey(){
    return UUID.randomUUID().toString();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
