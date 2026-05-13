package com.memecommerce.order.app;

import com.memecommerce.order.app.plan.PatchOrderPlan;
import com.memecommerce.order.app.policy.patch.PatchOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderPatchApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PatchOrderResponse;
import com.memecommerce.order.port.usecase.query.GetValidOrderQuery;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderPatchApplicationServiceImplV1 implements OrderPatchApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final PatchOrderPolicyV1 patchOrderPolicy;
  private final OrderCommandServiceV1 orderCommandService;

  @Override
  public PatchOrderResponse patch(PatchOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getOrderedSub());

    Order order =
        orderQueryService.getOwnedPayableOrder(
            GetValidOrderQuery.of(
                request.getId(), request.getIdempotencyKey(), request.getOrderedSub()));

    ProductSnapshot productSnapshot =
        productQueryOutboundPort.findOnSaleSnapshotById(order.getProductId());

    PatchOrderPlan plan = patchOrderPolicy.plan(request, order, productSnapshot);

    PatchTxnResult result = orderCommandService.patch(plan.getTxnCommand());
    return PatchOrderResponse.from(result);
  }
}
