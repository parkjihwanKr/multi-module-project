package com.memecommerce.product.app.crud;

import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.product.app.crud.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.crud.cleanup.ProductFileWork;
import com.memecommerce.product.app.crud.policy.UpdateProductPolicyImplV1;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.crud.service.ProductCrudServiceV1;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchProductApplicationServiceImplV1 implements PatchProductApplicationServiceV1 {

  private final ProductCrudServiceV1 crudService;
  private final UpdateProductPolicyImplV1 policy;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final ProductFileCleanupCoordinator fileCleanupCoordinator;
  // private final ProductCatalogOutboxComposer catalogOutboxComposer;

  // NOT ALLOWED PRODUCT_STATUS = REVIEW_PENDING
  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
    UserIdentitySnapshot user =
        userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product before = crudService.existAndValidById(request.getId(), user.getSub());
    policy.validate(request, user, before);
    String name = request.getName() == null ? before.getName() : request.getName();

    ProductFileWork fileWork = null;

    try {
      fileWork = fileCleanupCoordinator.replaceFilesIfChanged(request, user);

      PatchTxnResult updated =
          crudService.patch(
              PatchTxnCommand.of(
                  request.getId(),
                  request.getUserSub(),
                  name,
                  before.getOwnerNickname(),
                  request.getDescription(),
                  before.getStatus(),
                  request.getQuantity(),
                  request.getPrice(),
                  request.getCategory(),
                  request.getColor(),
                  request.getSize(),
                  request.getCoverImageKey(),
                  request.getImageKeyList(),
                  request.getCertificateKeyList(),
                  request.getCertVisibility(),
                  request.getTags(),
                  request.isSearchable(),
                  before.getName(),
                  before.getCreatedAt(),
                  before.getVer(),
                  request.getSaleStartAt(),
                  request.getSaleEndAt()));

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

    Product before = crudService.existAndValidById(request.getId(), user.getSub());
    policy.validateTags(request, user, before);

    PatchTagTxnResult afterResult =
        crudService.patchTag(
            PatchProductTagsTxnCommand.of(
                before.getId(),
                request.getProductTags(),
                before.getVer()));

    return PatchProductTagsResponse.of(
        afterResult.getId(),
        afterResult.getTags().stream().map(String::valueOf).toList(),
        afterResult.getUpdatedAt());
  }
}
