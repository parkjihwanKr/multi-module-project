package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;

public interface ProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest request);
  UpdateProductResult update(UpdateProductRequest request);
  void softDeleteOfRestore(DeleteProductRequest request);
  GetProductResult getDetails(String productId, String sub);
  PageResult<GetSummarizedProductResponse> getSummarizedProductPage(
      GetSummarizedProductPageRequest request);
  ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request);
  void checkDuplicateName(String name);
}
