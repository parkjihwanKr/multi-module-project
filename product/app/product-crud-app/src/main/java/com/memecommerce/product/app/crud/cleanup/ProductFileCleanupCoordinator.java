package com.memecommerce.product.app.crud.cleanup;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductFileCleanupCoordinator {

  private final FileOutboundPortV1 fileOutboundPort;

  public ProductFileWork createFiles(
      CreateProductDraftRequest request,
      UserIdentitySnapshot user,
      String productId,
      String ownerPubId
  ) {
    EnqueueProductFileCleanupCommand cleanupHandle =
        fileOutboundPort.createProductFilesWithCleanupHandle(
            CreateProductFilesCommand.of(
                fileMetas(request.getCertificates(), request.getCertificateKeyList()),
                fileMetas(request.getImages(), request.getImageKeyList()),
                user.getSub(),
                productId,
                ownerPubId,
                request.getName(),
                request.getCoverImageKey()));

    return ProductFileWork.of(cleanupHandle);
  }

  public ProductFileWork replaceFilesIfChanged(
      PatchProductRequest request,
      UserIdentitySnapshot user
  ) {
    boolean changeCerts = request.getCertificates() != null;
    boolean changeImages = request.getImages() != null;

    if (!changeCerts && !changeImages) {
      return ProductFileWork.empty(user.getSub());
    }

    EnqueueProductFileCleanupCommand cleanupHandle =
        fileOutboundPort.replaceProductFilesWithCleanupHandle(
            ReplaceProductFilesCommand.of(
                request.getCertificates(),
                request.getImages(),
                user.getSub(),
                user.getNickname()));

    return ProductFileWork.of(cleanupHandle);
  }

  public void enqueueCleanupQuietly(ProductFileWork work) {
    if (work == null || !work.hasCleanupTarget()) {
      return;
    }

    try {
      fileOutboundPort.enqueueProductFileCleanupOutbox(work.cleanupHandle());
    } catch (Exception ignore) {
      // 상태 변경/트랜잭션 실패의 주 예외를 덮지 않는다.
    }
  }

  private static List<S3ObjectMeta> fileMetas(
      List<S3ObjectMeta> provided, List<String> keys
  ) {
    if (provided != null && !provided.isEmpty()) {
      return provided;
    }
    if (keys == null || keys.isEmpty()) {
      return List.of();
    }
    return keys.stream()
        .filter(key -> key != null && !key.isBlank())
        .map(key -> S3ObjectMeta.builder().key(key.trim()).build())
        .toList();
  }
}
