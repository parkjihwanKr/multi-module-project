package com.memecommerce.order.app.service;

import com.memecommerce.inventory.port.service.InventoryServiceV1;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.usecase.command.CancelOrderCommand;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.result.CreateOrderResult;
import com.memecommerce.order.app.usecase.result.PrepareOrderResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.result.CreateTxnResult;
import com.memecommerce.order.port.usecase.result.PrepareTxnResult;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2{

  private final OrderPolicies policies;
  private final OrderServiceV1 orderService;
  private final UserServiceV1 userService;
  private final ProductServiceV1 productService;
  private final InventoryServiceV1 inventoryService;
  private final InventoryReservationServiceV1 inventoryReservationService;

  private final OrderTxnRepositoryV1 orderTxnRepository;

  @Override
  public PrepareOrderResult prepareOrder(PrepareOrderCommand command) {
    // 1) 오케스트레이션: 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 오케스트레이션: 판매중 스냅샷 확보(판매중 규칙은 productService 안으로)
    ProductSnapshot productSnapshot = productService.findOnSaleSnapshotById(command.getProductId());

    // 3) 오케스트레이션: 중복 여부 조회(UX/정책 분기용)
    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getProductId(), command.getOrderedSub());

    // 4) 정책(규칙): 30초/overwrite/duplicated 결정을 policy가 전담
    PrepareOrderPlan plan = policies.getPrepare().plan(command, productSnapshot, existingOpt);

    // 5) 오케스트레이션: 트랜잭션 실행은 repo가 담당
    PrepareTxnResult result = orderTxnRepository.prepare(plan.getTxnCommand());

    // 6) 응답: duplicated도 policy 결과를 반영
    return PrepareOrderResult.from(result, plan.isDuplicated());
  }

  @Override
  public CreateOrderResult create(CreateOrderCommand command){
    // 1) 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 해당하는 상품 존재하는지?
    ProductSnapshot productSnapshot = productService.findOnSaleSnapshotById(command.getProductId());

    // 3) 오케스트레이션: 중복 여부 조회(UX/정책 분기용)
    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getId());

    // 4) 주문 생성 정책에 맞는지?
    CreateOrderPlan plan = policies.getCreate().plan(command, productSnapshot, existingOpt);

    // 5) 오케스트레이션: 트랜잭션 실행은 repo가 담당
    CreateTxnResult result = orderTxnRepository.create(plan.getTxnCommand());

    // 6) 응답
    return CreateOrderResult.from(result);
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
