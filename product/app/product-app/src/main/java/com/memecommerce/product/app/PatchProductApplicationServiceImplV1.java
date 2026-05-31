package com.memecommerce.product.app;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchProductApplicationServiceImplV1 implements PatchProductApplicationServiceV1 {
  
  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;

  @Override
  public PatchProductResponse update(PatchProductRequest request) {
    // 1) 호출자와 현재 상품 스냅샷을 먼저 조회한다.
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getUserSub());

    Product before = queryService.existAndValidById(
        request.getId(), userIdentitySnapshot.getSub());
    policies.validateUpdate(request, userIdentitySnapshot, before);

    // 2) 파일 교체가 필요한 경우를 대비해 cleanup handle 을 준비한다.
    EnqueueProductFileCleanupCommand cleanupHandle
        = EnqueueProductFileCleanupCommand.of(userIdentitySnapshot.getSub());
    boolean changeCerts = request.getCertificates() != null;
    boolean changeImages = request.getImages() != null;

    try {
      if (changeCerts || changeImages) {
        cleanupHandle = fileOutboundPort.replaceProductFilesWithCleanupHandle(
            ReplaceProductFilesCommand.of(
                request.getCertificates(), request.getImages(),
                userIdentitySnapshot.getSub(), userIdentitySnapshot.getNickname()));
      }

      // 3) 기존 상품과 요청 값을 합쳐 최종 수정 payload 를 만든다.
      UpdateProductCommand command
          = UpdateProductCommand.of(
              before, request, userIdentitySnapshot.getSub());

      // 4) 상품과 재고 변경을 하나의 트랜잭션으로 반영한다.
      UpdateTxnResult updated =
          productCommandService.update(
              UpdateTxnCommand.from(before, command, request));

      // 5) 트랜잭션 완료 후 최종 재고를 다시 조회한다.
      InventorySnapshot inventorySnapshot = inventoryQueryOutboundPort.getById(updated.getId());
      return PatchProductResponse.from(
          updated, inventorySnapshot.getAvailableQty(), inventorySnapshot.getTotalQty());
    } catch (RuntimeException e) {
      // 6) 실패 시 파일 정리는 outbox 로 넘긴다.
      enqueueCleanupQuietly(cleanupHandle, cleanupHandle != null && !cleanupHandle.isEmpty());
      throw e;
    }
  }

  @Override
  public PatchProductTagsResponse patchTags(PatchProductTagsRequest request) {
    // 1) 호출자와 현재 상품 스냅샷을 먼저 조회한다.
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 상품 조회
    Product before = queryService.existAndValidById(
        request.getId(), userIdentitySnapshot.getSub());

    // 3) 태그 수정 가능한지 확인
    policies.validatePatchTags(request, userIdentitySnapshot, before);

    // 4) 상품 태그 수정
    Product after = productCommandService.patchTag(
        PatchProductTagsCommand.from(before.getId(), request));

    // 5) 최종 응답
    return PatchProductTagsResponse.from(after);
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
}
