package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogApplicationServiceImplV1 implements
    CommerceCatalogApplicationServiceV1 {

  private final CatalogPolicies policies;
  private final CommerceMetricCommandOutboundPortV1 metricCommandOutboundPort;
  private final CommerceCatalogQueryServiceV1 queryService;
  private final GetFeaturedCommerceCatalogPage featuredPage;

  public CommerceCatalogApplicationServiceImplV1(
      CatalogPolicies policies, CommerceMetricCommandOutboundPortV1 metricCommandOutboundPort,
      CommerceCatalogQueryServiceV1 queryService) {
    this(policies, metricCommandOutboundPort, queryService, null);
  }

  @Override
  public PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request){
    policies.validateGetSummaryPage(request);
    if (!request.isMine() && request.getStatuses().contains(CommerceCatalogStatus.POLICY_VIOLATION))
      return PageResult.empty();

    var query = GetCommerceCatalogSummaryQuery.from(request);
    PageResult<CommerceCatalog> commerceCatalogPage = featuredPage == null
        ? queryService.getSummaryPage(query) : featuredPage.getPage(query);

    return GetCommerceCatalogSummaryResponse.listOf(commerceCatalogPage);
  }

  @Override
  public GetCommerceCatalogItemResponse getItem(String id) {
    CommerceCatalog commerceCatalog = queryService.getById(id);
    if (commerceCatalog.getStatus() == CommerceCatalogStatus.POLICY_VIOLATION)
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.NOT_FOUND);
    long viewCount = commerceCatalog.getViewCount();
    if (CommerceCatalogStatus.ON_SALE.equals(commerceCatalog.getStatus())) {
      try {
        viewCount = metricCommandOutboundPort.incrementViewCount(
            commerceCatalog.getSourceType().getCode(), commerceCatalog.getSourceId());
      } catch (RuntimeException exception) {
        // 조회수 집계 실패는 카탈로그 상세 조회를 실패시키지 않는다.
        viewCount = commerceCatalog.getViewCount();
      }
    }
    return GetCommerceCatalogItemResponse.from(commerceCatalog, viewCount);
  }

  @Override
  public void checkDuplicateName(String name) {
    String normalizedName = normalizedName(name);
    if (queryService.checkDuplicateName(normalizedName))
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.ALREADY_EXISTS);
  }

  private String normalizedName(String name) {
    return ValidationAssert.requireNonBlank("name", name).trim();
  }
}
