package com.memecommerce.order.app;

import com.memecommerce.order.app.policy.GetOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderGetApplicationServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderGetApplicationServiceImplV1 implements OrderGetApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final GetOrderPolicyV1 getOrderPolicy;

  @Override
  public GetOrderResponse get(GetOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getSub());

    Order order = orderQueryService.findById(request.getId());
    getOrderPolicy.plan(request, order);

    return GetOrderResponse.from(order);
  }
}
