package com.memecommerce.product.infra.export.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductOwnerNicknameCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandOutboundPortImplV1 implements ProductCommandOutboundPortV1 {
  private final ProductSnapshotDdbOutboundAdapterImplV1 adapter;
  private final Clock clock;

  @Override
  public java.util.List<String> deleteFailedFileDraft(String productId, String sourceOutboxId) {
    return adapter.deleteFailedFileDraft(productId, sourceOutboxId, getNow());
  }

  @Override
  public void synchronizeStockStatus(String productId) {
    adapter.synchronizeStockStatus(productId, getNow());
  }

  @Override
  public void validateDraft(CreateProductDraftCommand command) {
    adapter.validateCreateDraft(command, getNow());
  }

  @Override
  public ProductSnapshot createDraft(CreateProductDraftCommand command) {
    return toSnapshot(adapter.createDraft(command, getNow()));
  }

  @Override
  public ProductSnapshot patchOnSaleStatus(PatchProductStatusCommand command) {
    return toSnapshot(adapter.patchOnSaleStatus(command, getNow()));
  }

  @Override
  public ProductSnapshot patchSaleEndedStatus(PatchProductStatusCommand command) {
    return toSnapshot(adapter.patchSaleEndedStatus(command, getNow()));
  }

  @Override
  public void patchOwnerNickname(PatchProductOwnerNicknameCommand command) {
    adapter.patchOwnerNickname(command, getNow());
  }

  private static ProductSnapshot toSnapshot(Product product) {
    return ProductSnapshot.of(
        product.getId(),
        product.getUserSub(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getStatus().getCode(),
        product.getCoverImageKey(),
        product.getVer());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
