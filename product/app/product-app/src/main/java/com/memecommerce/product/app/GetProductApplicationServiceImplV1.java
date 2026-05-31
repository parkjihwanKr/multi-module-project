package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.app.GetProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.response.GetProductResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductApplicationServiceImplV1
    implements GetProductApplicationServiceV1 {

  private final ProductServiceV1 productService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public GetProductResponse getDetails(GetProductDetailsRequest request) {
    Product product = productService.findById(request.getId());
    boolean isOwner = policies.isOwner(product, request.getSub());
    validateDeletedAccess(product, request.getSub());
    return isOwner ? GetProductResponse.fromOwner(product) : GetProductResponse.fromPublic(product);
  }

  @Override
  public PageResult<GetSummarizedProductResponse> getSummaryPage(
      GetSummarizedProductPageRequest request) {
    policies.validateGetSummarizedProductPage(request);
    validateDeletedSummaryAccess(request);
    PageResult<Product> productPageResult = productService.getSummarizedProductPage(request);
    List<Product> visibleProducts = filterDeletedProducts(productPageResult.getItems(), request.getOwnerSub());
    return GetSummarizedProductResponse.listOf(
        visibleProducts,
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  private void validateDeletedAccess(Product product, String sub) {
    if (product.getStatus() != ProductStatus.DELETED) return;
    if (!canAccessDeletedProducts(sub))
      throw new SecurityException("soft deleted product is not accessible for this role");
  }

  private void validateDeletedSummaryAccess(GetSummarizedProductPageRequest request) {
    if (request == null) return;
    if (request.getStatus() == null || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus()))
      return;
    if (!canAccessDeletedProducts(request.getOwnerSub()))
      throw new SecurityException("soft deleted products are not accessible for this role");
  }

  private boolean canAccessDeletedProducts(String sub) {
    if (sub == null || sub.isBlank()) return false;

    UserIdentitySnapshot identitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
    if (identitySnapshot == null || identitySnapshot.getRole() == null) return false;
    String role = identitySnapshot.getRole();
    return "ADMIN".equals(role) || "SELLER".equals(role);
  }

  private List<Product> filterDeletedProducts(List<Product> products, String sub) {
    if (products == null || products.isEmpty() || canAccessDeletedProducts(sub))
      return products;
    return products.stream()
        .filter(product -> product.getStatus() != ProductStatus.DELETED)
        .toList();
  }
}
