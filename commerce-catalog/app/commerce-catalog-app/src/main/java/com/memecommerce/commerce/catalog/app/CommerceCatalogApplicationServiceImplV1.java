package com.memecommerce.commerce.catalog.app;

import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.export.CommerceCatalogSearchOutboundPortV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetEmojiItemSummaryResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.SearchCatalogsResponse;
import com.memecommerce.commerce.catalog.port.usecase.result.SearchCatalogResult;
import com.memecommerce.common.pagination.PageResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogApplicationServiceImplV1 implements
    CommerceCatalogApplicationServiceV1 {

  private final CatalogPolicies policies;
  private final CommerceCatalogQueryServiceV1 queryService;
  private final CommerceCatalogSearchOutboundPortV1 searchOutboundPort;

  @Override
  public PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request){
    policies.validateGetSummaryPage(request);

    PageResult<CommerceCatalog> commerceCatalogPage
        = queryService.getSummaryPage(GetCommerceCatalogSummaryQuery.from(request));

    return GetCommerceCatalogSummaryResponse.listOf(commerceCatalogPage);
  }

  @Override
  public PageResult<GetEmojiItemSummaryResponse> getEmojiItemSummaryPage(
      GetEmojiItemSummaryRequest request){
    policies.validateGetEmojiItemSummaryPage(request);

    PageResult<CommerceCatalog> commerceCatalogPage
        = queryService.getEmojiItemSummaryPage(
            GetEmojiItemSummaryQuery.from(request, CommerceCatalogType.EMOJI_ITEM));

    return GetEmojiItemSummaryResponse.listOf(commerceCatalogPage);
  }

  @Override
  public PageResult<SearchCatalogsResponse> search(SearchCatalogsRequest request) {
    // 1) 검색 요청 검증
    policies.validateObject(request);

    // 2) App 요청 객체를 검색 Command로 변환
    SearchCatalogsCommand command = SearchCatalogsCommand.from(request);

    // 3) Wiring 계층에서 결정한 검색 Provider로 상품 검색
    PageResult<SearchCatalogResult> pageResult = searchOutboundPort.search(command);

    // 4) port Result를 adapters 응답 Response로 변환
    return pageResult.mapItems(SearchCatalogsResponse::from);
  }
}
