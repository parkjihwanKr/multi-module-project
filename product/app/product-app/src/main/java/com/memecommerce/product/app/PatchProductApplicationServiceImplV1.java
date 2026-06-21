package com.memecommerce.product.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.utils.UseCaseSupport;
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
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.port.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PatchProductApplicationServiceImplV1 implements PatchProductApplicationServiceV1 {
  
  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 productCommandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final InventoryQueryOutboundPortV1 inventoryQueryOutboundPort;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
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

      String productCatalogPayloadToJson =
          commerceCatalogOutboxOutboundPort.serialize(
              SerializeProductCatalogCommand.of(
                  before.getId(), request.getName(), request.getDescription(),
                  request.getPrice().toPlainString(), request.getColor().getCode(),
                  request.getSize().getCode(), before.getUserSub(),
                  before.getOwnerNickname(), request.getCoverImageKey(),
                  request.getTags().stream().map(CatalogTag::getCode).toList(),
                  request.isSearchable(), before.getSearchBoostScore(),
                  before.getStatus().getCode(),
                  UseCaseSupport.isoInstant(before.getCreatedAt()),
                  UseCaseSupport.isoInstant(request.getSaleStartAt()),
                  UseCaseSupport.isoInstant(request.getSaleEndAt())));

      // 4) 상품과 재고 변경을 하나의 트랜잭션으로 반영한다.
      String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

      PatchTxnResult updated =
          productCommandService.patch(PatchTxnCommand.from(
              before, request, catalogOutboxId, productCatalogPayloadToJson, before.getVer()));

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

    String productCatalogPayloadToJson =
        commerceCatalogOutboxOutboundPort.serialize(
            SerializeProductCatalogCommand.of(
                before.getId(), before.getName(), before.getDescription(),
                before.getPrice().toPlainString(), before.getColor().getCode(),
                before.getSize().getCode(), before.getUserSub(),
                before.getOwnerNickname(), before.getCoverImageKey(),
                request.getProductTags().stream().map(CatalogTag::getCode).toList(),
                before.isSearchable(), before.getSearchBoostScore(),
                before.getStatus().getCode(),
                UseCaseSupport.isoInstant(before.getCreatedAt()),
                UseCaseSupport.isoInstant(before.getSaleStartAt()),
                UseCaseSupport.isoInstant(before.getSaleEndAt())));

    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

    // 4) 상품 태그 수정
    PatchTagTxnResult afterResult = productCommandService.patchTag(
        PatchProductTagsTxnCommand.from(
            before.getId(), before.getVer(), request, catalogOutboxId, productCatalogPayloadToJson));

    // 5) 최종 응답
    return PatchProductTagsResponse.from(afterResult);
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
