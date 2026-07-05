package com.memecommerce.product.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.product.app.access.ProductDeletedAccessPolicy;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import com.memecommerce.product.contract.usecase.response.GetProductSummaryResponse;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.usecase.result.GetProductSummaryResult;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductApplicationServiceImplV1 implements GetProductApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "PRODUCT";

  private final ProductQueryServiceV1 queryService;
  private final ProductPolicies policies;
  private final ProductDeletedAccessPolicy deletedAccessPolicy;
  private final CommerceMetricCommandOutboundPortV1 commerceMetricCommandOutboundPort;
  private final CommerceMetricQueryOutboundPortV1 commerceMetricQueryOutboundPort;

  @Override
  public GetProductResponse getDetails(GetProductDetailsRequest request) {
    Product product = queryService.getById(request.getId());

    boolean canAccessDeletedProduct =
        product.getStatus() == ProductStatus.DELETED
            && deletedAccessPolicy.canAccessDeletedProducts(request.getSub());

    policies.validateGetDetails(product, canAccessDeletedProduct);

    boolean isOwner = policies.isOwner(product, request.getSub());
    if (isOwner) {
      long viewCount = commerceMetricQueryOutboundPort.getViewCount(METRIC_TARGET_TYPE, product.getId());
      return GetProductResponse.ofOwner(
          product.getId(),
          product.getName(),
          product.getDescription(),
          decimal(product.getPrice()),
          product.getStatus() == null ? null : product.getStatus().getCode(),
          product.getCategory() == null ? null : product.getCategory().getCode(),
          product.getColor() == null ? null : product.getColor().getCode(),
          product.getSize() == null ? null : product.getSize().getCode(),
          product.getOwnerNickname(),
          product.getCreatedAt(),
          product.getCertificateKeyList(),
          product.getImageKeyList(),
          product.getCoverImageKey(),
          product.isCertVisibility(),
          viewCount);
    }

    commerceMetricCommandOutboundPort.incrementViewCount(METRIC_TARGET_TYPE, product.getId());
    long viewCount = commerceMetricQueryOutboundPort.getViewCount(METRIC_TARGET_TYPE, product.getId());
    return GetProductResponse.ofPublic(
        product.getId(),
        product.getName(),
        product.getDescription(),
        decimal(product.getPrice()),
        product.getStatus() == null ? null : product.getStatus().getCode(),
        product.getCategory() == null ? null : product.getCategory().getCode(),
        product.getColor() == null ? null : product.getColor().getCode(),
        product.getSize() == null ? null : product.getSize().getCode(),
        product.getOwnerNickname(),
        product.getCreatedAt(),
        product.getImageKeyList(),
        product.getCoverImageKey(),
        product.isCertVisibility(),
        viewCount);
  }

  @Override
  public PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request
  ) {
    policies.validateGetSummarizedProductPage(request);
    deletedAccessPolicy.validateDeletedSummaryAccess(request);

    GetProductSummaryPageQuery query = GetProductSummaryPageQuery.from(request);
    PageResult<GetProductSummaryResult> productPageResult =
        queryService.getSummaryPage(query);

    List<GetProductSummaryResult> visibleProducts =
        deletedAccessPolicy.filterDeletedProducts(
            productPageResult.getItems(),
            request.getOwnerSub());

    return PageResult.of(
        visibleProducts.stream()
            .map(result -> GetProductSummaryResponse.of(
                result.getId(),
                result.getName(),
                result.getDescription(),
                result.getPrice(),
                result.getCategory() == null ? null : result.getCategory().getCode(),
                result.getOwnerNickname(),
                result.getCreatedAt(),
                result.getCertificateKeyList(),
                result.getImageKeyList(),
                result.getCoverImageKey(),
                result.isCertVisibility()))
            .toList(),
        productPageResult.getNextCursor(),
        productPageResult.isHasMore());
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }

}
