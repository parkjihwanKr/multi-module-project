package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;

public interface ProductCommandServiceV1 {
  Product createDraft(CreateProductDraftCommand command);
  Product update(UpdateProductCommand command);
  Product approve(ApproveRejectProductCommand command);
  Product reject(ApproveRejectProductCommand command);
  Product softDelete(ApproveRejectProductCommand command);
  Product restore(ApproveRejectProductCommand command);
}
