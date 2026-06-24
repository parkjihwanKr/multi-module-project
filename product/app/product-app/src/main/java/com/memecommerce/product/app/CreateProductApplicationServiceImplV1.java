package com.memecommerce.product.app;

import com.memecommerce.product.app.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.cleanup.ProductFileWork;
import com.memecommerce.product.app.composer.ProductCatalogOutboxComposer;
import com.memecommerce.product.app.composer.ProductCatalogOutboxDraft;
import com.memecommerce.product.app.id.ProductIdGenerator;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductApplicationServiceImplV1 implements CreateProductApplicationServiceV1 {

  private final Clock clock;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductFileCleanupCoordinator fileCleanupCoordinator;
  private final ProductCatalogOutboxComposer catalogOutboxComposer;
  private final ProductIdGenerator productIdGenerator;

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    policies.validateCreateDraft(request, user);

    ProductFileWork fileWork = null;

    try {
      fileWork = fileCleanupCoordinator.createFiles(request, user);

      String productId = productIdGenerator.generate();
      long searchBoostScore = 0L;
      ProductStatus status = ProductStatus.REVIEW_PENDING;
      Instant now = Instant.now(clock);

      ProductCatalogOutboxDraft catalogOutbox =
          catalogOutboxComposer.forCreateDraft(
              productId,
              request,
              user,
              status,
              searchBoostScore,
              now);

      CreateTxnResult created =
          productCommandService.create(
              CreateTxnCommand.from(
                  request,
                  productId,
                  user.getNickname(),
                  status,
                  searchBoostScore,
                  now,
                  catalogOutbox.getOutboxId(),
                  catalogOutbox.getPayloadJson()));

      return CreateProductDraftResponse.of(
          created.getId(),
          created.getName(),
          created.getDescription(),
          created.getPrice(),
          created.getCategory().getCode(),
          created.getColor().getCode(),
          created.getSize().getCode(),
          created.getOwnerNickname(),
          created.getCreatedAt(),
          created.getCertificateKeyList(),
          created.getImageKeyList(),
          created.getTags().stream().map(tag -> tag.getCode()).toList(),
          created.isSearchable(),
          created.getSearchBoostScore(),
          created.getCoverImageKey(),
          created.getImageKeyList(),
          created.isCertVisibility(),
          created.getAvailQty(),
          created.getReservedQty(),
          created.getTotalQty());
    } catch (Exception e) {
      fileCleanupCoordinator.enqueueCleanupQuietly(fileWork);
      throw e;
    }
  }
}