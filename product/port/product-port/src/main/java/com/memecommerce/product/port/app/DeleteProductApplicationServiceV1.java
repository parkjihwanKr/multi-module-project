package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.DeleteProductRequest;

public interface DeleteProductApplicationServiceV1 {
  void softDeleteOfRestore(DeleteProductRequest request);
}
