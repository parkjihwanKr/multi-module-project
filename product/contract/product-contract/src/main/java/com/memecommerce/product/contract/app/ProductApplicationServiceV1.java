package com.memecommerce.product.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import com.memecommerce.product.contract.usecase.response.GetProductSummaryResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;

public interface ProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest request);
  PatchProductResponse patch(PatchProductRequest request);
  void softDeleteOfRestore(DeleteProductRequest request);
  GetProductResponse getDetails(GetProductDetailsRequest request);
  PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request);
  ApproveRejectProductResponse approveOrReject(ApproveRejectProductRequest request);
  void checkDuplicateName(String name);
  PatchProductTagsResponse patchTags(PatchProductTagsRequest request);
}
