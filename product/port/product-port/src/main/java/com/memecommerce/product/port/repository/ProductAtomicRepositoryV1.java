package com.memecommerce.product.port.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import java.time.Instant;

public interface ProductAtomicRepositoryV1 {
  void createDraft(Product product);
  Product update(UpdateProductCommand command, Instant now);
  Product approve(ApproveRejectProductCommand command, Instant now);
  Product reject(ApproveRejectProductCommand command, Instant now);
  Product softDelete(SoftDeleteRestoreProductCommand command, Instant now);
  Product restore(SoftDeleteRestoreProductCommand command, Instant now);
  Product updateSoldOut(String id, Instant now);
  Product patchTags(PatchProductTagsCommand command, Instant now);
  long incrementViewCount(String id);
}
