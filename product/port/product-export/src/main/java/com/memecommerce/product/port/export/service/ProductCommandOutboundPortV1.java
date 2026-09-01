package com.memecommerce.product.port.export.service;

import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;

public interface ProductCommandOutboundPortV1 {
  ProductSnapshot createDraft(CreateProductDraftCommand command);
  ProductSnapshot patchOnSaleStatus(PatchProductStatusCommand command);
  ProductSnapshot patchSaleEndedStatus(PatchProductStatusCommand command);
}
