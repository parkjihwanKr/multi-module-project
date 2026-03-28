package com.memecommerce.product.app.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.snapshot.InventorySnapshot;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.query.CreateProductQuery;
import com.memecommerce.product.port.usecase.query.UpdateProductQuery;
import com.memecommerce.product.port.usecase.request.CreateProductRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.CreateProductResponse;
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
  // Product 영역 인프라
  private final ProductServiceV1 productService;
  private final ProductQueryServiceV1 productQueryService;

  // 외부 영역 인프라
  private final UserQueryOutboundPortV1 userOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final InventoryCommandOutboundPortV1 InventoryCommandOutboundPort;

  @Override
  public CreateProductResponse create(CreateProductRequest request) {
    // 1) 유저 닉네임 추출
    String userSub = request.getUserSub();
    String nickname = userOutboundPort.isAllowedRoleAndGetNickname(userSub);

    // 2) 파일 작업(메타 저장) - 외부 인프라(S3) 정리는 실패 시 outbox로
    EnqueueProductFileCleanupCommand cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      // 2-1) 파일 메타 생성(있을 때만) → cleanupHandle 확보
      cleanupHandle = fileOutboundPort.createProductFilesWithCleanupHandle(
          CreateProductFilesCommand.of(
              request.getCertificates(), request.getImages(), userSub, nickname));
      fileTaskDone = (cleanupHandle != null && !cleanupHandle.isEmpty());

      // 2-2) "상품 + 재고 분리 구현
      Product product = productQueryService.create(CreateProductQuery.of(request));
      InventorySnapshot inventorySnapshot
          = InventoryCommandOutboundPort.restock(product.getId(), request.getQuantity());

      // 3) 응답
      return CreateProductResponse.from(
          product, inventorySnapshot.getAvailableQty(),
          inventorySnapshot.getReservedQty(), inventorySnapshot.getTotalQty());
    } catch (Exception e) {
      if (fileTaskDone) {
        try {
          fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
        } catch (Exception ignore) {
          // outbox put 실패는 운영 알람 대상(CloudWatch 등)
        }
      }
      throw e;
    }
  }

  @Override
  public UpdateProductResult update(UpdateProductRequest request) {
    // 1) 사용자 검증
    String userSub = request.getUserSub();
    String nickname = userOutboundPort.isAllowedRoleAndGetNickname(userSub);

    // 2) 기존 상품 로드 + 소유자 검증
    Product before = productService.existAndValidById(request.getId(), userSub);

    // 3) 기존 상품 이미지/증명서 비지니스 로직
    // 3-1) request의 image, certificates null : 유지
    // 3-2) request의 image, certificates not null : 삭제 후 생성(S3 구조 상, 수정이 없음.)
    EnqueueProductFileCleanupCommand cleanupHandle = EnqueueProductFileCleanupCommand.of(userSub);
    boolean changeCerts = request.getCertificates() != null;
    boolean changeImages = request.getImages() != null;

    try {
      if (changeCerts || changeImages)
        cleanupHandle = fileOutboundPort.replaceProductFilesWithCleanupHandle(
            ReplaceProductFilesCommand.of(
                request.getCertificates(), request.getImages(), userSub, nickname));

      // 4) product, inventory 업데이트
      Product updated = productQueryService.update(
          UpdateProductQuery.of(before, request, nickname));
      InventorySnapshot inventorySnapshot
          = InventoryCommandOutboundPort.update(updated.getId(), request.getQuantity());

      // 5) 상품 수정 결과 반환
      return UpdateProductResult.from(
          updated, inventorySnapshot.getAvailableQty(), inventorySnapshot.getTotalQty());

    } catch (RuntimeException e) {
      // 5) 실패 보상: "이번 작업에서 새로 생성된 파일들" 정리(outbox)
      if (cleanupHandle != null && !cleanupHandle.isEmpty()) {
        try {
          fileOutboundPort.enqueueProductFileCleanupOutbox(cleanupHandle);
        } catch (RuntimeException outboxFail) {
          // TODO: CloudWatch alarm
        }
      }
      throw e;
    }
  }

  @Override
  public void delete(DeleteProductCommand command) {
    // 1) 사용자 검증 (권한 등)
    String userSub = command.getUserSub();
    userOutboundPort.validateUserOrThrow(userSub);

    // 2) 상품 조회 + 소유자 검증(여기서 한 번만 read)
    Product product = productService.existAndValidById(command.getId(), userSub);

    // 3) 삭제 대상 파일 key 수집
    List<String> keys = new ArrayList<>();
    if (product.getImageKeyList() != null)
      keys.addAll(product.getImageKeyList());
    if (product.getCertificateKeyList() != null)
      keys.addAll(product.getCertificateKeyList());

    // 4) 상품 삭제(원자적: owner 조건부 삭제)
    productService.deleteOwnedById(command.getId(), userSub);

    // 5) 파일 삭제(검증된 key만 삭제하도록 FileService가 내부에서 필터링)
    if (!keys.isEmpty()) {
      fileOutboundPort.deleteOwnedProductFilesByKeys(
          DeleteOwnedProductFilesCommand.of(userSub, keys));
    }
  }

  @Override
  public GetProductResult getDetails(String productId, String sub) {
    Product product = productService.findById(productId);

    boolean isOwner = (sub != null && sub.equals(product.getUserSub()));
    return isOwner ? GetProductResult.fromOwner(product)
        : GetProductResult.fromPublic(product);
  }

  @Override
  public PageResult<GetSummarizedProductResult> getProductsPage(
      Map<String, String> query, String sub) {
    PageResult<Product> productPageResult = productService.getProductsPage(query, sub);
    return GetSummarizedProductResult.listOf(
        productPageResult.getItems(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }
}
