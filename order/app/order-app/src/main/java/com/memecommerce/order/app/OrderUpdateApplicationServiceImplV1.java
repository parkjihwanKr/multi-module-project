package com.memecommerce.order.app;

import com.memecommerce.order.app.plan.UpdateOrderPlan;
import com.memecommerce.order.app.policy.UpdateOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderUpdateApplicationServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;
import com.memecommerce.order.port.usecase.query.GetValidOrderQuery;
import com.memecommerce.order.port.usecase.txn.result.UpdateTxnResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderUpdateApplicationServiceImplV1 implements OrderUpdateApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final UpdateOrderPolicyV1 updateOrderPolicy;

  @Override
  public UpdateOrderResponse update(UpdateOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    Order order =
        orderQueryService.getOwnedPayableOrder(
            GetValidOrderQuery.of(
                request.getId(), request.getIdempotencyKey(), request.getOrderedSub()));

    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(order.getProductId());

    UpdateOrderPlan plan = updateOrderPolicy.plan(request, order, productSnapshot);

    UpdateTxnResult result = null;
    return UpdateOrderResponse.from(result);
  }
}
