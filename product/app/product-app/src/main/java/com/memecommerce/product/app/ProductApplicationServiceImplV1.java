package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.port.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.port.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.port.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.port.app.GetProductApplicationServiceV1;
import com.memecommerce.product.port.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.app.SearchProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.request.DeleteProductRequest;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.port.usecase.response.GetProductResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.port.usecase.response.SearchProductsResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductApplicationServiceImplV1
    implements ProductApplicationServiceV1 {

  private final ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService;
  private final CheckProductApplicationServiceV1 checkProductApplicationService;
  private final CreateProductApplicationServiceV1 createProductApplicationService;
  private final DeleteProductApplicationServiceV1 deleteProductApplicationService;
  private final GetProductApplicationServiceV1 getProductApplicationService;
  private final PatchProductApplicationServiceV1 patchProductApplicationService;
  private final SearchProductApplicationServiceV1 searchProductApplicationService;

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    return createProductApplicationService.createDraft(request);
  }
  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
    return patchProductApplicationService.update(request);
  }

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request){
    deleteProductApplicationService.softDeleteOfRestore(request);
  }
  @Override
  public GetProductResponse getDetails(GetProductDetailsRequest request){
    return getProductApplicationService.getDetails(request);
  }

  @Override
  public PageResult<GetSummarizedProductResponse> getSummaryPage(
      GetSummarizedProductPageRequest request) {
    return getProductApplicationService.getSummaryPage(request);
  }
  @Override
  public ApproveRejectProductResponse approveOrReject(
      ApproveRejectProductRequest request) {
    return approveRejectProductApplicationService.approveOrReject(request);
  }

  @Override
  public void checkDuplicateName(String name) {
    checkProductApplicationService.checkDuplicateName(name);
  }

  @Override
  public PageResult<SearchProductsResponse> search(
      SearchProductsRequest request) {
    return searchProductApplicationService.search(request);
  }

  @Override
  public PatchProductTagsResponse patchTags(PatchProductTagsRequest request) {
    return patchProductApplicationService.patchTags(request);
  }
}
