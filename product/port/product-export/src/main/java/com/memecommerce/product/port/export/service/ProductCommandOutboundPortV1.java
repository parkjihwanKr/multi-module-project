package com.memecommerce.product.port.export.service;

import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductOwnerNicknameCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;

public interface ProductCommandOutboundPortV1 {
  /** 기존 상품에 연결되어 보상 삭제에서 제외해야 하는 S3 키를 반환한다. */
  java.util.List<String> deleteFailedFileDraft(String productId, String sourceOutboxId);

  void synchronizeStockStatus(String productId);

  void validateDraft(CreateProductDraftCommand command);

  ProductSnapshot createDraft(CreateProductDraftCommand command);

  ProductSnapshot patchOnSaleStatus(PatchProductStatusCommand command);

  ProductSnapshot patchSaleEndedStatus(PatchProductStatusCommand command);

  void patchOwnerNickname(PatchProductOwnerNicknameCommand command);
}
