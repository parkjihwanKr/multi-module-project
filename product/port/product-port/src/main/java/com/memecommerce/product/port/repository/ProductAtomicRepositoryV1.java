package com.memecommerce.product.port.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import java.time.Instant;

public interface ProductAtomicRepositoryV1 {
  Product approve(ApproveRejectProductTxnCommand command, Instant now);
  Product reject(ApproveRejectProductTxnCommand command, Instant now);
  Product softDelete(SoftDeleteRestoreProductTxnCommand command, Instant now);
  Product restore(SoftDeleteRestoreProductTxnCommand command, Instant now);
  Product updateSoldOut(String id, Instant now);
  Product patchTags(PatchProductTagsTxnCommand command, Instant now);
  long incrementViewCount(String id);
}
