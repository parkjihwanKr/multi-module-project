package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;

public interface ProductCommandServiceV1 {
  ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command);

  ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command);

  SoftDeleteProductTxnResult softDelete(SoftDeleteRestoreProductTxnCommand command);

  SoftDeleteProductTxnResult restore(SoftDeleteRestoreProductTxnCommand command);
}
