package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductApplicationServiceImplV1 implements ProductApplicationServiceV1 {
  private final ProductServiceV1 productService;
  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    policies.validateCreateDraft(request);

    String userSub = request.getUserSub();
    String nickname = userQueryOutboundPort.isAllowedRoleAndGetNickname(userSub);

    EnqueueProductFileCleanupCommand cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      cleanupHandle = fileOutboundPort.createProductFilesWithCleanupHandle(
          CreateProductFilesCommand.of(
              request.getCertificates(), request.getImages(), userSub, nickname));
      fileTaskDone = cleanupHandle != null && !cleanupHandle.isEmpty();

      Product product =
          productCommandService.createDraft(CreateProductDraftCommand.from(request, nickname));
      InventorySnapshot inventorySnapshot =
          inventoryCommandOutboundPort.restock(product.getId(), request.getQuantity());

      return CreateProductDraftResponse.from(
          product,
          inventorySnapshot.getAvailableQty(),
          inventorySnapshot.getReservedQty(),
          inventorySnapshot.getTotalQty());
    } catch (Exception e) {
      if (fileTaskDone) {
        try {
          fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
        } catch (Exception ignore) {
          // CloudWatch alarm is handled outside this boundary.
        }
      }
      throw e;
    }
  }

  @Override
  public UpdateProductResult update(UpdateProductRequest request) {
    String userSub = request.getUserSub();
    String nickname = userQueryOutboundPort.isAllowedRoleAndGetNickname(userSub);

    Product before = productService.existAndValidById(request.getId(), userSub);
    policies.validateUpdate(before, request);

    EnqueueProductFileCleanupCommand cleanupHandle = EnqueueProductFileCleanupCommand.of(userSub);
    boolean changeCerts = request.getCertificates() != null;
    boolean changeImages = request.getImages() != null;

    try {
      if (changeCerts || changeImages) {
        cleanupHandle = fileOutboundPort.replaceProductFilesWithCleanupHandle(
            ReplaceProductFilesCommand.of(
                request.getCertificates(), request.getImages(), userSub, nickname));
      }

      Product updated =
          productCommandService.update(UpdateProductCommand.of(before, request, nickname));
      InventorySnapshot inventorySnapshot = request.getQuantity() == null
          ? inventoryQueryOutboundPort.getById(updated.getId())
          : inventoryCommandOutboundPort.update(updated.getId(), request.getQuantity());

      return UpdateProductResult.from(
          updated, inventorySnapshot.getAvailableQty(), inventorySnapshot.getTotalQty());
    } catch (RuntimeException e) {
      if (cleanupHandle != null && !cleanupHandle.isEmpty()) {
        try {
          fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
        } catch (RuntimeException outboxFail) {
          // CloudWatch alarm is handled outside this boundary.
        }
      }
      throw e;
    }
  }

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    String userSub = request.getUserSub();
    userQueryOutboundPort.validateUserOrThrow(userSub);

    Product product = productService.existAndValidById(request.getId(), userSub);
    policies.validateDelete(product, userSub);
    ApproveRejectProductCommand command = ApproveRejectProductCommand.of(userSub, request.getId());

    if (request.isFlags()) {
      productCommandService.softDelete(command);
      return;
    }

    productCommandService.restore(command);
  }

  @Override
  public GetProductResult getDetails(String productId, String sub) {
    Product product = productService.findById(productId);
    boolean isOwner = policies.isOwner(product, sub);
    return isOwner ? GetProductResult.fromOwner(product) : GetProductResult.fromPublic(product);
  }

  @Override
  public PageResult<GetSummarizedProductResponse> getSummarizedProductPage(
      GetSummarizedProductPageRequest request) {
    policies.validateGetSummarizedProductPage(request);
    PageResult<Product> productPageResult = productService.getSummarizedProductPage(request);
    return GetSummarizedProductResponse.listOf(
        productPageResult.getItems(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    // 0) 상수 선언
    final String id = request.getId();
    final String sub = request.getSub();
    final boolean flags = request.isFlags();

    // 1) Admin 권한 검증
    userQueryOutboundPort.validAdminRole(sub);

    // 2) Product approve or reject 검증
    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    // 3) flags에 따라, Product approve/reject 요청
    Product after = flags
        ? productCommandService.approve(ApproveRejectProductCommand.of(sub, id))
        : productCommandService.reject(ApproveRejectProductCommand.of(sub, id));

    // 4) 최종응답
    return ApproveRejectProductResponse.from(after, flags);
  }

  @Override
  public void checkDuplicateName(String name) {
    policies.validateCheckDuplicateName(name);
    productQueryService.assertNameNotDuplicated(name);
  }
}
