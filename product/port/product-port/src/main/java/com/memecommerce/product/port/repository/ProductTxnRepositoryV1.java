package com.memecommerce.product.port.repository;

import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import java.time.Instant;

public interface ProductTxnRepositoryV1 {
  CreateTxnResult create(CreateTxnCommand cmd);
  PatchTxnResult patch(PatchTxnCommand cmd, Instant now);
  ApproveRejectProductTxnResult approve(ApproveRejectProductCommand command, Instant now);
  ApproveRejectProductTxnResult reject(ApproveRejectProductCommand command, Instant now);
}
