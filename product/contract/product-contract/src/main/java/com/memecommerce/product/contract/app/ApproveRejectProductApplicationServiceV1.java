package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;

public interface ApproveRejectProductApplicationServiceV1 {
  ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request);
}
