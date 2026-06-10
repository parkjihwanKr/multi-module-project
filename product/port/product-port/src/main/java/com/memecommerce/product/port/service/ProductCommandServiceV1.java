package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;

public interface ProductCommandServiceV1 {
  ApproveRejectProductTxnResult approve(ApproveRejectProductCommand command);
  ApproveRejectProductTxnResult reject(ApproveRejectProductCommand command);
  Product softDelete(SoftDeleteRestoreProductCommand command);
  Product restore(SoftDeleteRestoreProductCommand command);
  CreateTxnResult create(CreateTxnCommand txnCommand);
  PatchTxnResult patch(PatchTxnCommand txnCommand);
  Product patchTag(PatchProductTagsCommand command);
  long incrementViewCount(String id);
}
