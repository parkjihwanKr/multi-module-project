package com.memecommerce.order.app;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.app.policy.softdelete.DeleteRestoreOrderPolicyV1;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderDeleteRestoreApplicationServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderDeleteRestoreApplicationServiceImplV1
    implements OrderDeleteRestoreApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final OrderQueryServiceV1 orderQueryService;
  private final DeleteRestoreOrderPolicyV1 deleteRestoreOrderPolicy;
  private final OrderCommandServiceV1 orderCommandService;

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    userOutboundPort.validateUserOrThrow(request.getSub());

    Order order = orderQueryService.getById(request.getId());
    DeleteRestoreOrderPlan plan = deleteRestoreOrderPolicy.plan(request, order);

    orderCommandService.softDeleteOrRestore(
        DeleteRestoreCommand.of(plan.getOrderId(), plan.isFlag(), plan.getExpectedVer()));
  }
}
