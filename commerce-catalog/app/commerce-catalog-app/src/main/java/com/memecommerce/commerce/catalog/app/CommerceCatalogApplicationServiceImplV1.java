package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogApplicationServiceImplV1 implements
    CommerceCatalogApplicationServiceV1 {

  private final CatalogPolicies policies;
  private final CommerceMetricCommandOutboundPortV1 metricCommandOutboundPort;
  private final CommerceCatalogQueryServiceV1 queryService;

  @Override
  public PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request){
    policies.validateGetSummaryPage(request);

    PageResult<CommerceCatalog> commerceCatalogPage
        = queryService.getSummaryPage(GetCommerceCatalogSummaryQuery.from(request));

    return GetCommerceCatalogSummaryResponse.listOf(commerceCatalogPage);
  }

  @Override
  public GetCommerceCatalogItemResponse getItem(String id) {
    CommerceCatalog commerceCatalog = queryService.getById(id);
    long viewCount = commerceCatalog.getViewCount();
    if (CommerceCatalogStatus.ON_SALE.equals(commerceCatalog.getStatus())) {
      try {
        viewCount = metricCommandOutboundPort.incrementViewCount(
            commerceCatalog.getSourceType().getCode(), commerceCatalog.getSourceId());
      } catch (RuntimeException exception) {
        // 조회수 집계 실패는 상세 상품 조회를 실패시키지 않는다.
        viewCount = commerceCatalog.getViewCount();
      }
    }
    return GetCommerceCatalogItemResponse.from(commerceCatalog, viewCount);
  }
}
