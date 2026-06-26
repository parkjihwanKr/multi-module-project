package com.memecommerce.product.app;

import com.memecommerce.product.app.composer.ProductCatalogOutboxComposer;
import com.memecommerce.product.app.composer.ProductCatalogOutboxDraft;
import com.memecommerce.product.app.notification.ProductStatusNotificationSender;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveRejectProductApplicationServiceImplV1
    implements ApproveRejectProductApplicationServiceV1 {

  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductCatalogOutboxComposer catalogOutboxComposer;
  private final ProductStatusNotificationSender notificationSender;

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    String id = request.getId();
    String sub = request.getSub();
    boolean approve = request.isFlags();

    userQueryOutboundPort.validAdminRole(sub);

    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    ProductCatalogOutboxDraft catalogOutbox =
        approve
            ? catalogOutboxComposer.forApprove(before)
            : catalogOutboxComposer.forReject(before);

    ApproveRejectProductTxnResult result =
        approve
            ? productCommandService.approve(
            ApproveRejectProductTxnCommand.of(
                sub,
                id,
                catalogOutbox.getOutboxId(),
                catalogOutbox.getPayloadJson()))
            : productCommandService.reject(
                ApproveRejectProductTxnCommand.of(
                    sub,
                    id,
                    catalogOutbox.getOutboxId(),
                    catalogOutbox.getPayloadJson()));

    if (approve) {
      notificationSender.approved(before, sub, result.getId());
    } else {
      notificationSender.rejected(before, sub, result.getId());
    }

    return ApproveRejectProductResponse.of(
        result.getId(),
        result.getStatus().getCode(),
        result.getUpdatedAt(),
        approve);
  }
}