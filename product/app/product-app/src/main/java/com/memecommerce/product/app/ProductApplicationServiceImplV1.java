package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductApplicationServiceImplV1 implements ProductApplicationServiceV1 {
  private final ProductServiceV1 productService;
  private final ProductQueryServiceV1 productQueryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    policies.validateCreateDraft(request);

    // 1) 호출자 정보를 먼저 확인한다.
    String userSub = request.getUserSub();
    String nickname = userQueryOutboundPort.isAllowedRoleAndGetNickname(userSub);

    // 2) 영속화 전에 파일 정리용 cleanup handle 을 준비한다.
    EnqueueProductFileCleanupCommand cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      cleanupHandle = fileOutboundPort.createProductFilesWithCleanupHandle(
          CreateProductFilesCommand.of(
              request.getCertificates(), request.getImages(), userSub, nickname));
      fileTaskDone = cleanupHandle != null && !cleanupHandle.isEmpty();

      // 3) 상품, 재고, 이름 유니크 레코드를 한 번에 저장한다.
      CreateTxnResult created =
          productCommandService.create(CreateTxnCommand.from(request, nickname));

      // 4) 저장이 끝난 초안 정보를 응답으로 반환한다.
      return CreateProductDraftResponse.from(created);
    } catch (Exception e) {
      // 5) 중간 실패 시 파일 정리는 outbox 로 위임한다.
      enqueueCleanupQuietly(cleanupHandle, fileTaskDone);
      throw e;
    }
  }

  @Override
  public UpdateProductResult update(UpdateProductRequest request) {
    // 1) 호출자와 현재 상품 스냅샷을 먼저 조회한다.
    String userSub = request.getUserSub();
    String nickname = userQueryOutboundPort.isAllowedRoleAndGetNickname(userSub);

    Product before = productService.existAndValidById(request.getId(), userSub);
    policies.validateUpdate(before, request);

    // 2) 파일 교체가 필요한 경우를 대비해 cleanup handle 을 준비한다.
    EnqueueProductFileCleanupCommand cleanupHandle = EnqueueProductFileCleanupCommand.of(userSub);
    boolean changeCerts = request.getCertificates() != null;
    boolean changeImages = request.getImages() != null;

    try {
      if (changeCerts || changeImages) {
        cleanupHandle = fileOutboundPort.replaceProductFilesWithCleanupHandle(
            ReplaceProductFilesCommand.of(
                request.getCertificates(), request.getImages(), userSub, nickname));
      }

      // 3) 기존 상품과 요청 값을 합쳐 최종 수정 payload 를 만든다.
      UpdateProductCommand command = UpdateProductCommand.of(before, request, nickname);

      // 4) 상품과 재고 변경을 하나의 트랜잭션으로 반영한다.
      UpdateTxnResult updated =
          productCommandService.update(
              UpdateTxnCommand.from(before, command, request));

      // 5) 트랜잭션 완료 후 최종 재고를 다시 조회한다.
      InventorySnapshot inventorySnapshot = inventoryQueryOutboundPort.getById(updated.getId());
      return UpdateProductResult.from(
          updated, inventorySnapshot.getAvailableQty(), inventorySnapshot.getTotalQty());
    } catch (RuntimeException e) {
      // 6) 실패 시 파일 정리는 outbox 로 넘긴다.
      enqueueCleanupQuietly(cleanupHandle, cleanupHandle != null && !cleanupHandle.isEmpty());
      throw e;
    }
  }

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request) {
    // 1) 호출자와 현재 상품 소유권을 검증한다.
    String userSub = request.getUserSub();
    userQueryOutboundPort.validateUserOrThrow(userSub);

    Product product = productService.existAndValidById(request.getId(), userSub);
    policies.validateDelete(product, userSub);
    ApproveRejectProductCommand command = ApproveRejectProductCommand.of(userSub, request.getId());

    // 2) 상품 상태를 먼저 변경한다.
    Product after =
        request.isFlags()
            ? productCommandService.softDelete(command)
            : productCommandService.restore(command);

    // 3) 알림 실패가 이미 반영된 상태 변경을 되돌리지는 않게 한다.
    sendProductStatusQuietly(
        request.isFlags()
            ? SendProductStatusCommand.softDeleted(
                after.getUserSub(), userSub, after.getId(), after.getName(), after.getOwnerNickname())
            : SendProductStatusCommand.restored(
                after.getUserSub(), userSub, after.getId(), after.getName(), after.getOwnerNickname()));
  }

  @Override
  public GetProductResult getDetails(String productId, String sub) {
    Product product = productService.findById(productId);
    boolean isOwner = policies.isOwner(product, sub);
    validateDeletedAccess(product, sub);
    return isOwner ? GetProductResult.fromOwner(product) : GetProductResult.fromPublic(product);
  }

  @Override
  public PageResult<GetSummarizedProductResponse> getSummarizedProductPage(
      GetSummarizedProductPageRequest request) {
    policies.validateGetSummarizedProductPage(request);
    validateDeletedSummaryAccess(request);
    PageResult<Product> productPageResult = productService.getSummarizedProductPage(request);
    List<Product> visibleProducts = filterDeletedProducts(productPageResult.getItems(), request.getOwnerSub());
    return GetSummarizedProductResponse.listOf(
        visibleProducts,
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  @Override
  public ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request) {
    // 1) 관리자 권한과 현재 상품 상태를 검증한다.
    final String id = request.getId();
    final String sub = request.getSub();
    final boolean flags = request.isFlags();

    userQueryOutboundPort.validAdminRole(sub);

    Product before = productQueryService.getById(id);
    policies.validateApprove(before.getStatus());

    // 2) 승인 또는 반려 상태 변경을 먼저 반영한다.
    Product after =
        flags
            ? productCommandService.approve(ApproveRejectProductCommand.of(sub, id))
            : productCommandService.reject(ApproveRejectProductCommand.of(sub, id));

    // 3) 상태 저장 이후의 알림 실패는 허용한다.
    sendProductStatusQuietly(
        flags
            ? SendProductStatusCommand.approved(
                after.getUserSub(), sub, after.getId(), after.getName(), after.getOwnerNickname())
            : SendProductStatusCommand.rejected(
                after.getUserSub(), sub, after.getId(), after.getName(), after.getOwnerNickname()));

    // 4) 최종 상태를 응답으로 반환한다.
    return ApproveRejectProductResponse.from(after, flags);
  }

  @Override
  public void checkDuplicateName(String name) {
    policies.validateCheckDuplicateName(name);
    productQueryService.assertNameNotDuplicated(name);
  }

  private void enqueueCleanupQuietly(
      EnqueueProductFileCleanupCommand cleanupHandle, boolean fileTaskDone) {
    if (!fileTaskDone) {
      return;
    }
    try {
      fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
    } catch (Exception ignore) {
      // CloudWatch 알람은 바깥 경계에서 처리한다.
    }
  }

  private void sendProductStatusQuietly(SendProductStatusCommand command) {
    try {
      notificationCommandOutboundPort.sendProductStatus(command);
    } catch (RuntimeException ignore) {
      // 상태 변경은 이미 반영되었고, 알림 재시도는 바깥 경계에서 처리한다.
    }
  }

  private void validateDeletedAccess(Product product, String sub) {
    if (product.getStatus() != ProductStatus.DELETED) return;
    if (!canAccessDeletedProducts(sub))
      throw new SecurityException("soft deleted product is not accessible for this role");
  }

  private void validateDeletedSummaryAccess(GetSummarizedProductPageRequest request) {
    if (request == null) return;
    if (request.getStatus() == null || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus()))
      return;
    if (!canAccessDeletedProducts(request.getOwnerSub()))
      throw new SecurityException("soft deleted products are not accessible for this role");
  }

  private List<Product> filterDeletedProducts(List<Product> products, String sub) {
    if (products == null || products.isEmpty() || canAccessDeletedProducts(sub))
      return products;
    return products.stream()
        .filter(product -> product.getStatus() != ProductStatus.DELETED)
        .toList();
  }

  private boolean canAccessDeletedProducts(String sub) {
    if (sub == null || sub.isBlank()) return false;

    UserIdentitySnapshot identitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
    if (identitySnapshot == null || identitySnapshot.getRole() == null) return false;
    String role = identitySnapshot.getRole();
    return "ROLE_ADMIN".equals(role) || "ROLE_SELLER".equals(role);
  }
}
