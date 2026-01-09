package com.memecommerce.order.app.service;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.plan.CreateOrderPlan;
import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.usecase.command.CancelOrderCommand;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.result.CancelOrderResult;
import com.memecommerce.order.app.usecase.result.CreateOrderResult;
import com.memecommerce.order.app.usecase.result.PrepareOrderResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.usecase.result.CancelTxnResult;
import com.memecommerce.order.port.usecase.result.CreateTxnResult;
import com.memecommerce.order.port.usecase.result.PrepareTxnResult;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2{

  private final OrderPolicies policies;
  private final OrderServiceV1 orderService;
  private final UserServiceV1 userService;
  private final ProductServiceV1 productService;

  private final OrderTxnRepositoryV1 orderTxnRepository;

  @Override
  public PrepareOrderResult prepareOrder(PrepareOrderCommand command) {
    // 1) 오케스트레이션: 사용자 검증,
    // userService#getUserSnapshot에서 validateUserOrThrow와 같은 처리가 있음.
    UserSnapshot userSnapshot = null;
    if (command.getUseProfileShippingInfo())
      userSnapshot = userService.getUserSnapshot(command.getOrderedSub());
    else
      userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 오케스트레이션: 판매중 스냅샷 확보(판매중 규칙은 productService 안으로)
    ProductSnapshot productSnapshot
        = productService.findOnSaleSnapshotById(command.getProductId());

    // 3) 오케스트레이션: 중복 여부 조회(UX/정책 분기용)
    Optional<Order> existingOpt
        = orderService.findPrepareByProductIdAndSub(command.getProductId(), command.getOrderedSub());

    // 4) 정책(규칙): 30초/overwrite/duplicated 결정을 policy가 전담
    PrepareOrderPlan plan
        = policies.getPrepare().plan(command, productSnapshot, existingOpt, userSnapshot);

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

    // 3) 오케스트레이션: 중복 여부 조회(UX/정책 분기용), 'PREPARE' 상태의 주문만 생성 가능
    Optional<Order> existingOpt = orderService.getPrepareOrderOpt(command.getId());

    // 4) 주문 생성 정책에 맞는지?
    CreateOrderPlan plan = policies.getCreate().plan(command, productSnapshot, existingOpt);

    // 5) 오케스트레이션: 트랜잭션 실행은 repo가 담당
    CreateTxnResult result = orderTxnRepository.create(plan.getTxnCommand());

    // 6) 응답
    return CreateOrderResult.from(result);
  }

  @Override
  public CancelOrderResult cancel(CancelOrderCommand command) {
    // 1) 사용자 검증
    userService.validateUserOrThrow(command.getOrderedSub());

    // 2) 주문이 PREPARE 상태인지 + orderedSub 소유자 검증까지 포함해서 조회
    Order preparedOrder = orderService.findByIdAndSub(command.getId(), command.getOrderedSub());

    // 3) 취소 정책 (PREPARE만 허용 + txnCmd 조립)
    CancelOrderPlan plan = policies.getCancel().plan(command, preparedOrder);

    // 4) 트랜잭션 실행
    CancelTxnResult result = orderTxnRepository.cancel(plan.getTxnCommand());

    // 5) 응답
    return CancelOrderResult.from(result);
  }

}
