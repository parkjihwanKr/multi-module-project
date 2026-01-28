package com.memecommerce.product.app.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.model.ProductFileCleanupHandle;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.txn.ProductCatalogTxnRepositoryV1;
import com.memecommerce.product.port.usecase.command.CreateProductCommand;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductApplicationServiceImplV1 implements ProductApplicationServiceV1 {
  // Product 영역 인프라
  private final ProductServiceV1 productService;
  private final ProductCatalogTxnRepositoryV1 productCatalogTxnRepository;

  // 외부 영역 인프라
  private final UserOutboundPortV1 userOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  // private final InventoryOutboundPortV1 inventoryOutboundPort;

  @Override
  public CreateProductResult create(CreateProductCommand command) {
    // 1) 유저 닉네임 추출
    String userSub = command.getUserSub();
    String nickname = userOutboundPort.isAllowedRoleAndGetNickname(userSub);

    // 2) 파일 작업(메타 저장) - 외부 인프라(S3) 정리는 실패 시 outbox로
    ProductFileCleanupHandle cleanupHandle = null;
    boolean fileTaskDone = false;

    try {
      // 2-1) 파일 메타 생성(있을 때만) → cleanupHandle 확보
      cleanupHandle = fileOutboundPort.createProductTask(
          command.getCertificates(), command.getImages(), userSub, nickname);
      fileTaskDone = (cleanupHandle != null && !cleanupHandle.isEmpty());

      // 2-2) "상품 + 재고 + 유니크"는 강한 트랜잭션 : 같이 묶여서 처리가 가능해야함.
      CreateTxnResult productResult =
          productCatalogTxnRepository.create(CreateProductCommand.toTxnCommand(command, nickname));

      // 3) 응답
      return CreateProductResult.from(productResult);
    } catch (Exception e) {
      if (fileTaskDone) {
        try {
          fileOutboundPort.enqueueCleanupForProductCreateFailed(cleanupHandle);
        } catch (Exception ignore) {
          // outbox put 실패는 운영 알람 대상(CloudWatch 등)
        }
      }
      throw e;
    }
  }

  @Override
  public UpdateProductResult update(UpdateProductCommand command) {
    // 1) 사용자 검증
    String userSub = command.getUserSub();
    String nickname = userOutboundPort.isAllowedRoleAndGetNickname(userSub);

    // 2) 기존 상품 로드 + 소유자 검증
    Product before = productService.existAndValidById(command.getId(), userSub);

    // 3) 기존 상품 이미지/증명서 비지니스 로직
    // 3-1) command의 image, certificates null : 유지
    // 3-2) command의 image, certificates not null : 삭제 후 생성(S3 구조 상, 수정이 없음.)
    ProductFileCleanupHandle cleanupHandle = ProductFileCleanupHandle.of(userSub);
    boolean changeCerts = command.getCertificates() != null;
    boolean changeImages = command.getImages() != null;

    try {
      if (changeCerts || changeImages)
        cleanupHandle = fileOutboundPort.deleteAndCreateProductTask(
            command.getCertificates(), command.getImages(), userSub, nickname);

      // 4) 업데이트 트랜잭션 실행 (권장: before 기반으로 txnCommand 구성)
      // - 여기서 "새 파일 keyList"를 product에 반영하는 책임이 있어야 함
      // - command가 keyList까지 포함한다면 그대로 쓰고,
      // - 아니라면 fileOutboundPort가 만든 key를 command에 주입하는 구조가 필요함(현재는 생략)
      var txnResult = productCatalogTxnRepository.update(
          UpdateProductCommand.toTxnCommand(command, before, nickname));
      return UpdateProductResult.from(txnResult);

    } catch (RuntimeException e) {
      // 5) 실패 보상: "이번 작업에서 새로 생성된 파일들" 정리(outbox)
      if (cleanupHandle != null && !cleanupHandle.isEmpty()) {
        try {
          fileOutboundPort.enqueueCleanupForProductCreateFailed(cleanupHandle);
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
      fileOutboundPort.deleteProductFilesByKeys(userSub, keys);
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
