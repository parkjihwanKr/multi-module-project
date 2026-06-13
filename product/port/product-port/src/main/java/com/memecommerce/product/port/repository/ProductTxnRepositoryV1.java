package com.memecommerce.product.port.repository;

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
import java.time.Instant;

public interface ProductTxnRepositoryV1 {
  CreateTxnResult create(CreateTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd, Instant now);
  ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command, Instant now);
  ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command, Instant now);
  SoftDeleteProductTxnResult softDelete(SoftDeleteRestoreProductTxnCommand command, Instant now);
  SoftDeleteProductTxnResult restore(SoftDeleteRestoreProductTxnCommand command, Instant now);
  PatchTagTxnResult patchTags(PatchProductTagsTxnCommand command, Instant now);
}
