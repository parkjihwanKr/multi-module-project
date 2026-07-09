package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;

public interface ProductApplicationServiceV1 {
  void softDeleteOfRestore(DeleteProductRequest request);
  ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request);
  void checkDuplicateName(String name);
}
