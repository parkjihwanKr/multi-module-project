package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.app.GetProductApplicationServiceV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.port.usecase.response.GetProductResponse;
import com.memecommerce.product.port.usecase.response.GetProductSummaryResponse;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductApplicationServiceImplV1 implements GetProductApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductCommandServiceV1 commandService;
  private final ProductPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public GetProductResponse getDetails(GetProductDetailsRequest request) {
    Product product = queryService.getById(request.getId());
    boolean canAccessDeletedProducts = product.getStatus() == ProductStatus.DELETED
        && canAccessDeletedProducts(request.getSub());

    policies.validateGetDetails(product, canAccessDeletedProducts);

    boolean isOwner = policies.isOwner(product, request.getSub());
    if (isOwner) return GetProductResponse.fromOwner(product);

    long viewCount = commandService.incrementViewCount(product.getId());
    return GetProductResponse.fromPublic(product, viewCount);
  }

  @Override
  public PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request) {
    policies.validateGetSummarizedProductPage(request);
    validateDeletedSummaryAccess(request);

    GetProductSummaryPageQuery query = GetProductSummaryPageQuery.from(request);
    PageResult<GetProductSummaryResult> productPageResult = queryService.getSummaryPage(query);
    List<GetProductSummaryResult> visibleProducts
        = filterDeletedProducts(productPageResult.getItems(), request.getOwnerSub());
    return PageResult.of(
        visibleProducts.stream()
            .map(GetProductSummaryResponse::from)
            .toList(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  private void validateDeletedSummaryAccess(GetProductSummaryPageRequest request) {
    if (request == null) return;
    if (request.getStatus() == null
        || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus()))
      return;
    if (!canAccessDeletedProducts(request.getOwnerSub()))
      throw new SecurityException("soft deleted products are not accessible for this role");
  }

  private boolean canAccessDeletedProducts(String sub) {
    UserIdentitySnapshot identitySnapshot = getIdentitySnapshot(sub);
    if (identitySnapshot == null || identitySnapshot.getRole() == null) return false;
    String role = identitySnapshot.getRole();
    return "ADMIN".equals(role) || "SELLER".equals(role);
  }

  private UserIdentitySnapshot getIdentitySnapshot(String sub) {
    if (sub == null || sub.isBlank()) return null;
    return userQueryOutboundPort.getIdentitySnapshot(sub);
  }

  private List<GetProductSummaryResult> filterDeletedProducts(List<GetProductSummaryResult> products, String sub) {
    if (products == null || products.isEmpty() || canAccessDeletedProducts(sub))
      return products;
    return products.stream()
        .filter(product -> product.getStatus() != ProductStatus.DELETED)
        .toList();
  }

  /*
   * TODO :
   *   1. Product Option 추가 : 카테고리 의류 선택 시, 상품에는 사이즈 XL, XLL, L, M, S과 같은 표준 사이즈 규정이 필요 - completed
   *   2. Product Option 추가 : 해당 상품의 색상 또한 고를 수 있어야 함. - completed
   *   3. Frontend 전용 상품 모두 보기에서 Product/MemeEmoji/Emoji 상품을 Page화한 페이지를 반환 - commerce-catalog 모듈 추가
   *   4. Product Search 응답 화면 필요 여부 확인 - commerce-catalog의 keyword 검색으로 흡수 검토
   *   5. Frontend 전용 MyPage 처리 방식 검토 - commerce-catalog가 아니라 my-commerce 또는 my-page 모듈 분리 검토
   *   6. emoji/meme-emoji 통합 조회 핸들러 필요 여부 - commerce-catalog의 type 필터로 처리
   */
}
