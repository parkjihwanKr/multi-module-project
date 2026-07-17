package com.memecommerce.product.app;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductEventTypes;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.query.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveRejectProductApplicationServiceImplV1
    implements ApproveRejectProductApplicationServiceV1 {

  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationOutboundPortV1 notificationOutboundPort;

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    String id = request.getId();
    String sub = request.getSub();
    boolean approve = request.isFlags();

    userQueryOutboundPort.validAdminRole(sub);

    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    ApproveRejectProductTxnResult result = null;
    if (approve) {
      result = productCommandService.approve(
          ApproveRejectProductTxnCommand.of(
              sub,
              id,
              before.getUserSub(),
              before.getName(),
              before.getOwnerNickname(),
              UUID.randomUUID().toString(),
              ProductEventTypes.PRODUCT_APPROVED,
              before.getVer(),
              generateId(),
              null));
    }else{
      result = productCommandService.reject(
          ApproveRejectProductTxnCommand.of(
              sub,
              id,
              before.getUserSub(),
              before.getName(),
              before.getOwnerNickname(),
              UUID.randomUUID().toString(),
              ProductEventTypes.PRODUCT_REJECTED,
              before.getVer(),
              generateId(),
              null));
    }
    notificationOutboundPort.createOutbox(
        approve
            ? CreateNotificationOutboxCommand.approve(
                before.getUserSub(),
                sub,
                result.getId(),
                before.getName(),
                before.getOwnerNickname())
            : CreateNotificationOutboxCommand.reject(
                before.getUserSub(),
                sub,
                result.getId(),
                before.getName(),
                before.getOwnerNickname()));

    return ApproveRejectProductResponse.of(
        result.getId(),
        result.getStatus().getCode(),
        result.getUpdatedAt(),
        approve);
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
