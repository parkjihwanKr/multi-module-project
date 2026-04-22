package com.memecommerce.order.app;

import com.memecommerce.order.app.plan.CancelOrderPlan;
import com.memecommerce.order.app.policy.CancelOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCancelApplicationServiceImplV1 implements OrderCancelApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final CancelOrderPolicyV1 cancelOrderPolicy;
  private final OrderCommandServiceV1 orderCommandService;

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(request.getProductId());

    Order order = orderQueryService.findByIdAndSub(request.getId(), request.getOrderedSub());
    if (order.getStatus().equals(OrderStatus.CANCELLED)) {
      return CancelOrderResponse.from(order);
    }

    CancelOrderPlan plan = cancelOrderPolicy.plan(request, order);
    Order cancelled = orderCommandService.cancelSync(plan.getTxnCommand());
    return CancelOrderResponse.from(cancelled);
  }
}
