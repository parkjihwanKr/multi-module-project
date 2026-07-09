package com.memecommerce.product.app;

import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.ApproveRejectProductRequest;
import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductApplicationServiceImplV1 implements ProductApplicationServiceV1 {

  private final ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService;
  private final CheckProductApplicationServiceV1 checkProductApplicationService;
  private final DeleteProductApplicationServiceV1 deleteProductApplicationService;

  @Override
  public void softDeleteOfRestore(DeleteProductRequest request){
    deleteProductApplicationService.softDeleteOfRestore(request);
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
}
