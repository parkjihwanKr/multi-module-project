package com.memecommerce.product.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.product.port.usecase.response.GetProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.port.usecase.response.SearchProductsResponse;

public interface ProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest request);
  PatchProductResponse patch(PatchProductRequest request);
  void softDeleteOfRestore(DeleteProductRequest request);
  GetProductResponse getDetails(GetProductDetailsRequest request);
  PageResult<GetSummarizedProductResponse> getSummaryPage(
      GetSummarizedProductPageRequest request);
  ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request);
  void checkDuplicateName(String name);
  PageResult<SearchProductsResponse> search(SearchProductsRequest request);
  PatchProductTagsResponse patchTags(PatchProductTagsRequest request);
}
