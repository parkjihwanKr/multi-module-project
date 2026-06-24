package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;

public interface DeleteProductApplicationServiceV1 {
  void softDeleteOfRestore(DeleteProductRequest request);
}
