package com.memecommerce.product.app.crud;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.app.crud.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.crud.cleanup.ProductFileWork;
import com.memecommerce.product.app.crud.policy.CreateProductPolicyImplV1;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductEventTypes;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.crud.service.ProductCrudServiceV1;
import com.memecommerce.product.port.crud.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.CreateTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;
import com.memecommerce.settlement.port.export.SettlementConsentOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductApplicationServiceImplV1 implements CreateProductApplicationServiceV1 {
  private static final Logger LOG =
      Logger.getLogger(CreateProductApplicationServiceImplV1.class.getName());

  private final Clock clock;
  private final ProductCrudServiceV1 productCrudService;
  private final CreateProductPolicyImplV1 policy;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final ProductFileCleanupCoordinator fileCleanupCoordinator;
  private final SettlementConsentOutboundPortV1 settlementConsent;

  public CreateProductApplicationServiceImplV1(Clock clock, ProductCrudServiceV1 productCrudService, CreateProductPolicyImplV1 policy,
      UserQueryOutboundPortV1 userQueryOutboundPort, ProductFileCleanupCoordinator fileCleanupCoordinator) {
    this(clock, productCrudService, policy, userQueryOutboundPort, fileCleanupCoordinator, userId -> true);
  }

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    settlementConsent.requireSubmissionConsent(request.getUserSub());
    long startedAt = System.nanoTime();
    UserIdentitySnapshot user = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());
    logPhase("user-identity", startedAt, request.getProductId());

    policy.validate(request, user);

    ProductFileWork fileWork = null;
    String productId = request.getProductId() == null ? generate() : request.getProductId();

    try {
      fileWork = fileCleanupCoordinator.createFiles(request, user, productId, user.getPubId());
      logPhase("files", startedAt, productId);
      ProductStatus status = ProductStatus.REVIEW_PENDING;
      Instant now = Instant.now(clock);

      CreateTxnResult created =
          productCrudService.create(
              CreateTxnCommand.of(
                  productId,
                  request.getUserSub(),
                  request.getName(),
                  user.getNickname(),
                  request.getDescription(),
                  request.getQuantity(),
                  request.getPrice(),
                  status,
                  request.getCategory(),
                  request.getColor(),
                  request.getSize(),
                  request.getTags(),
                  fileWork.coverImageKey(),
                  request.getThumbnailProductImageKey(),
                  fileWork.imageKeys(),
                  fileWork.certificateKeys(),
                  request.isCertificateVisible(),
                  now,
                  now,
                  request.getSaleStartAt(),
                  request.getSaleEndAt(),
                  generate(),
                  ProductEventTypes.PRODUCT_DRAFT_CREATED,
                  generate(),
                  "CREATED",
                  ProductCatalogPayloadJson.of(
                      productId,
                      request.getName(),
                      request.getDescription(),
                      request.getPrice(),
                      ProductCategory.from(request.getCategory()),
                      ProductColor.fromCodes(request.getColor()),
                      ProductSize.fromCodes(request.getSize()),
                      fileWork.certificateKeys(),
                      request.isCertificateVisible(),
                      request.getUserSub(),
                      user.getNickname(),
                      request.getThumbnailProductImageKey(),
                      request.getImageKeyList(),
                      CatalogTag.listOf(request.getTags()),
                      status,
                      now,
                      request.getSaleStartAt(),
                      request.getSaleEndAt())));
      logPhase("transaction", startedAt, productId);

      return CreateProductDraftResponse.of(
          created.getId(),
          created.getName(),
          created.getDescription(),
          created.getPrice(),
          created.getCategory().getCode(),
          created.getColor().stream().map(value -> value.getCode()).toList(),
          created.getSize().stream().map(value -> value.getCode()).toList(),
          created.getOwnerNickname(),
          created.getCreatedAt(),
          created.getCertificateKeyList(),
          created.getImageKeyList(),
          created.getTags().stream().map(tag -> tag.getCode()).toList(),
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

  public String generate() {
    return UUID.randomUUID().toString();
  }

  private static void logPhase(String phase, long startedAt, String productId) {
    long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000;
    LOG.info(
        () ->
            "product_draft phase="
                + phase
                + " elapsedMs="
                + elapsedMillis
                + " productId="
                + productId);
  }
}
