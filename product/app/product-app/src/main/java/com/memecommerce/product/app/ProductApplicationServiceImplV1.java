package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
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

  @Override
  public CreateProductDraftResponse createDraft(CreateProductDraftRequest request) {
    return createProductApplicationService.createDraft(request);
  }
  @Override
  public PatchProductResponse patch(PatchProductRequest request) {
    return patchProductApplicationService.patch(request);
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
  public PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request) {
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
  public PatchProductTagsResponse patchTags(PatchProductTagsRequest request) {
    return patchProductApplicationService.patchTags(request);
  }
}
