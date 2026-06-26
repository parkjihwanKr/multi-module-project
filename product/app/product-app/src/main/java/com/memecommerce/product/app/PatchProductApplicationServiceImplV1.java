package com.memecommerce.product.app;

import com.memecommerce.product.app.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.cleanup.ProductFileWork;
import com.memecommerce.product.app.composer.ProductCatalogOutboxComposer;
import com.memecommerce.product.app.composer.ProductCatalogOutboxDraft;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchProductApplicationServiceImplV1 implements PatchProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final ProductFileCleanupCoordinator fileCleanupCoordinator;
  private final ProductCatalogOutboxComposer catalogOutboxComposer;

  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product before = queryService.existAndValidById(request.getId(), user.getSub());
    policies.validateUpdate(request, user, before);

    ProductFileWork fileWork = null;

    try {
      fileWork = fileCleanupCoordinator.replaceFilesIfChanged(request, user);

      ProductCatalogOutboxDraft catalogOutbox =
          catalogOutboxComposer.forPatch(before, request);

      PatchTxnResult updated =
          productCommandService.patch(
              PatchTxnCommand.from(
                  before,
                  request,
                  catalogOutbox.getOutboxId(),
                  catalogOutbox.getPayloadJson(),
                  before.getVer()));

      InventorySnapshot inventorySnapshot =
          inventoryQueryOutboundPort.getById(updated.getId());

      return PatchProductResponse.of(
          updated.getId(),
          updated.getName(),
          updated.getDescription(),
          updated.getPrice().toPlainString(),
          updated.getCategory().getCode(),
          updated.getColor().getCode(),
          updated.getSize().getCode(),
          updated.getOwnerNickname(),
          updated.getCreatedAt(),
          updated.getUpdatedAt(),
          updated.getCertificateKeyList(),
          updated.getImageKeyList(),
          updated.getTags().stream().map(tag -> tag.getCode()).toList(),
          updated.isSearchable(),
          null,
          updated.getCoverImageKey(),
          updated.getImageKeyList(),
          updated.isCertVisibility(),
          inventorySnapshot.getAvailableQty(),
          inventorySnapshot.getTotalQty());
    } catch (RuntimeException e) {
      fileCleanupCoordinator.enqueueCleanupQuietly(fileWork);
      throw e;
    }
  }

  @Override
  public PatchProductTagsResponse patchTags(PatchProductTagsRequest request) {
    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    Product before = queryService.existAndValidById(request.getId(), user.getSub());
    policies.validatePatchTags(request, user, before);

    ProductCatalogOutboxDraft catalogOutbox =
        catalogOutboxComposer.forPatchTags(before, request.getProductTags());

    PatchTagTxnResult afterResult =
        productCommandService.patchTag(
            PatchProductTagsTxnCommand.from(
                before.getId(),
                before.getVer(),
                request,
                catalogOutbox.getOutboxId(),
                catalogOutbox.getPayloadJson()));

    return PatchProductTagsResponse.of(
        afterResult.getId(),
        afterResult.getTags().stream().map(String::valueOf).toList(),
        afterResult.getUpdatedAt());
  }
}