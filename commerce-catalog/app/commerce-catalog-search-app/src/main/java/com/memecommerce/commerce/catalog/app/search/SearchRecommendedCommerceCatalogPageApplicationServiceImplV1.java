package com.memecommerce.commerce.catalog.app.search;

import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchCursor;
import com.memecommerce.commerce.catalog.app.search.policy.CatalogSearchKeywordPolicy;
import com.memecommerce.commerce.catalog.app.search.policy.CatalogRecommendationQueryPolicy;
import com.memecommerce.commerce.catalog.port.export.service.ChatbotCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogVectorSearchServiceV1;
import com.memecommerce.commerce.catalog.port.search.usecase.CatalogSearchDocumentType;
import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.pagination.PageResult;
import java.util.Comparator;
import java.util.Objects;

public final class SearchRecommendedCommerceCatalogPageApplicationServiceImplV1
    implements CommerceCatalogSearchServiceV1 {

  private static final CatalogSearchDocumentType DOCUMENT_TYPE =
      CatalogSearchDocumentType.RECOMMENDATION;

  private final CommerceCatalogVectorSearchServiceV1 vectorService;
  private final CatalogSearchPageAssembler assembler;

  public SearchRecommendedCommerceCatalogPageApplicationServiceImplV1(
      CommerceCatalogVectorSearchServiceV1 vectorService,
      ChatbotCatalogQueryOutboundPortV1 catalogPort) {
    this.vectorService = Objects.requireNonNull(vectorService);
    this.assembler = new CatalogSearchPageAssembler(catalogPort, System::nanoTime);
  }

  @Override
  public PageResult<SearchCatalogsResponse> search(SearchCatalogsRequest command) {
    CatalogSearchCursor cursor = CatalogSearchCursor.decode(command, DOCUMENT_TYPE);
    if (CatalogSearchKeywordPolicy.isGreeting(command.getTitle())) {
      return PageResult.empty();
    }

    SearchCatalogsRequest recommendation = CatalogRecommendationQueryPolicy.resolve(command);
    // 1) 추천 후보 전체의 현재 공개 조건을 검증하고 광고 점수 순으로 정렬한다.
    long startedAt = System.nanoTime();
    var candidates = assembler.vectorCandidates(vectorService, recommendation, startedAt);
    var ranked =
        assembler.load(recommendation, candidates, startedAt).stream()
            // 같은 점수는 공급자가 반환한 의미 관련도 순서를 유지한다.
            .sorted(Comparator.comparingLong(ChatbotCatalogSnapshot::getSearchBoostScore).reversed())
            .toList();
    return assembler.page(command, DOCUMENT_TYPE, cursor, ranked);
  }
}
