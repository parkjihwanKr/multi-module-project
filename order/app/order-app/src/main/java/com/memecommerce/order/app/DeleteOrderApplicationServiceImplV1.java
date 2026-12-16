package com.memecommerce.order.app;

import com.memecommerce.order.app.plan.DeleteRestoreOrderPlan;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.contract.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteOrderApplicationServiceImplV1 implements DeleteOrderApplicationServiceV1 {
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final OrderQueryServiceV1 queryService;
  private final DeleteRestoreOrderPolicyImplV1 policy;
  private final OrderCommandServiceV1 commandService;

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    userQueryOutboundPort.validateUserOrThrow(request.getSub());

    Order order = queryService.getById(request.getId());
    DeleteRestoreOrderPlan plan = policy.plan(request, order);

    commandService.softDeleteOrRestore(
        DeleteRestoreCommand.of(plan.getOrderId(), plan.isFlag(), plan.getExpectedVer()));
  }
}
