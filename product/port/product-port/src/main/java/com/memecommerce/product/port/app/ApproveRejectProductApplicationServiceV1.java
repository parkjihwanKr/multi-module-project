package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;

public interface ApproveRejectProductApplicationServiceV1 {
  ApproveRejectProductResponse approveOrReject(
      ApproveRejectProductRequest request);
}
