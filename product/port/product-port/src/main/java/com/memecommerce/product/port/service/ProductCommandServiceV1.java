package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;

public interface ProductCommandServiceV1 {
  Product update(UpdateProductCommand command);
  Product approve(ApproveRejectProductCommand command);
  Product reject(ApproveRejectProductCommand command);
  Product softDelete(SoftDeleteRestoreProductCommand command);
  Product restore(SoftDeleteRestoreProductCommand command);
  CreateTxnResult create(CreateTxnCommand txnCommand);
  UpdateTxnResult update(UpdateTxnCommand txnCommand);
  Product patchTag(PatchProductTagsCommand command);
  long incrementViewCount(String id);
}
