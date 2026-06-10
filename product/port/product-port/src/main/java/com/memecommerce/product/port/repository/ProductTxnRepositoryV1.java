package com.memecommerce.product.port.repository;

import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import java.time.Instant;

public interface ProductTxnRepositoryV1 {
  CreateTxnResult create(CreateTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd, Instant now);
  ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command, Instant now);
  ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command, Instant now);
  void softDelete(SoftDeleteRestoreProductTxnCommand command, Instant now);
  void restore(SoftDeleteRestoreProductTxnCommand command, Instant now);
}
