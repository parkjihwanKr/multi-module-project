package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;

public interface ProductCommandServiceV1 {
  ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command);
  ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command);
  Product softDelete(SoftDeleteRestoreProductTxnCommand command);
  Product restore(SoftDeleteRestoreProductTxnCommand command);
  CreateTxnResult create(CreateTxnCommand txnCommand);
  PatchTxnResult patch(PatchTxnCommand txnCommand);
  Product patchTag(PatchProductTagsTxnCommand command);
  long incrementViewCount(String id);
}
