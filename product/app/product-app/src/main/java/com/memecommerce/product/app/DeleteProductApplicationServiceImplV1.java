package com.memecommerce.product.app;

import com.memecommerce.product.app.composer.ProductCatalogOutboxComposer;
import com.memecommerce.product.app.composer.ProductCatalogOutboxDraft;
import com.memecommerce.product.app.notification.ProductStatusNotificationSender;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DeleteProductApplicationServiceImplV1
    implements DeleteProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 commandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductCatalogOutboxComposer catalogOutboxComposer;
  private final ProductStatusNotificationSender notificationSender;

  private final Clock clock;

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    Instant now = Instant.now(clock);

    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product product = queryService.getById(request.getId());

    policies.validateDelete(request, now, user, product);

    ProductCatalogOutboxDraft catalogOutbox =
        catalogOutboxComposer.forCurrent(product);

    SoftDeleteRestoreProductTxnCommand command =
        request.isFlags()
            ? SoftDeleteRestoreProductTxnCommand.softDelete(
            product.getId(),
            user.getSub(),
            product.getStatus(),
            product.getVer(),
            now,
            catalogOutbox.getOutboxId(),
            catalogOutbox.getPayloadJson())
            : SoftDeleteRestoreProductTxnCommand.restore(
                product.getId(),
                user.getSub(),
                product.getStatus(),
                product.getPreviousStatus(),
                product.getVer(),
                now,
                catalogOutbox.getOutboxId(),
                catalogOutbox.getPayloadJson());

    SoftDeleteProductTxnResult result =
        request.isFlags()
            ? commandService.softDelete(command)
            : commandService.restore(command);

    if (request.isFlags()) {
      notificationSender.softDeleted(product, result.getSub(), result.getId());
    } else {
      notificationSender.restored(product, result.getSub(), result.getId());
    }
  }
}