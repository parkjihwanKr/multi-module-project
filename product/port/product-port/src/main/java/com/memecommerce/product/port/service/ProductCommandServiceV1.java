package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;

public interface ProductCommandServiceV1 {
  ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command);
  ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command);
  SoftDeleteProductTxnResult softDelete(SoftDeleteRestoreProductTxnCommand command);
  SoftDeleteProductTxnResult restore(SoftDeleteRestoreProductTxnCommand command);
  CreateTxnResult create(CreateTxnCommand txnCommand);
  PatchTxnResult patch(PatchTxnCommand txnCommand);
  PatchTagTxnResult patchTag(PatchProductTagsTxnCommand command);
  long incrementViewCount(String id);
}
