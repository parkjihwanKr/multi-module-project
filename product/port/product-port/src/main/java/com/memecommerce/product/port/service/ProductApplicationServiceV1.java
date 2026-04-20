package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import com.memecommerce.product.port.usecase.response.ApproveProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.RejectProductResponse;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import java.util.Map;

public interface ProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest command);
  UpdateProductResult update(UpdateProductRequest command);
  void delete(DeleteProductCommand command);
  GetProductResult getDetails(String productId, String sub);
  PageResult<GetSummarizedProductResult> getProductsPage(
      Map<String, String> query, String sub);
  ApproveProductResponse approve(ApproveRejectProductRequest request);
  void checkDuplicateName(String name);
  RejectProductResponse reject(ApproveRejectProductRequest request);
}
