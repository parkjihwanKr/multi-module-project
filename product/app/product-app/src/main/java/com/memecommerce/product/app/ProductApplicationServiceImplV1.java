package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteOwnedProductFilesCommand;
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
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.RejectProductResponse;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
  public void delete(DeleteProductCommand command) {
    String userSub = command.getUserSub();
    userQueryOutboundPort.validateUserOrThrow(userSub);

    Product product = productService.existAndValidById(command.getId(), userSub);
    policies.validateDelete(product, userSub);

    List<String> keys = new ArrayList<>();
    if (product.getImageKeyList() != null) {
      keys.addAll(product.getImageKeyList());
    }
    if (product.getCertificateKeyList() != null) {
      keys.addAll(product.getCertificateKeyList());
    }

    productService.deleteOwnedById(command.getId(), userSub);

    if (!keys.isEmpty()) {
      fileOutboundPort.deleteOwnedProductFilesByKeys(
          DeleteOwnedProductFilesCommand.of(userSub, keys));
    }
  }

  @Override
  public GetProductResult getDetails(String productId, String sub) {
    Product product = productService.findById(productId);
    boolean isOwner = policies.isOwner(product, sub);
    return isOwner ? GetProductResult.fromOwner(product) : GetProductResult.fromPublic(product);
  }

  @Override
  public PageResult<GetSummarizedProductResult> getProductsPage(
      Map<String, String> query, String sub) {
    policies.validateGetProductsPage(query, sub);
    PageResult<Product> productPageResult = productService.getProductsPage(query, sub);
    return GetSummarizedProductResult.listOf(
        productPageResult.getItems(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  @Override
  public ApproveProductResponse approve(ApproveRejectProductRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Product before = productQueryService.getById(request.getId());
    policies.validateApprove(before.getStatus());

    Product after =
        productCommandService.approve(ApproveRejectProductCommand.of(request.getSub(), before.getId()));

    return ApproveProductResponse.from(after);
  }

  @Override
  public RejectProductResponse reject(ApproveRejectProductRequest request) {
    userQueryOutboundPort.validAdminRole(request.getSub());

    Product before = productQueryService.getById(request.getId());
    policies.validateReject(before.getStatus());

    Product after =
        productCommandService.reject(ApproveRejectProductCommand.of(request.getSub(), before.getId()));

    return RejectProductResponse.from(after);
  }

  @Override
  public void checkDuplicateName(String name) {
    policies.validateCheckDuplicateName(name);
    productQueryService.assertNameNotDuplicated(name);
  }
}
