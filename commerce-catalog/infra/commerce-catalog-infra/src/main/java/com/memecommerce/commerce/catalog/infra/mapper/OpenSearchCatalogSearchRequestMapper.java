package com.memecommerce.commerce.catalog.infra.mapper;

import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogSearchDdbExpressions;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogSearchDdbSchema;
import com.memecommerce.commerce.catalog.infra.search.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.usecase.command.SearchCatalogsCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.opensearch.client.json.JsonData;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch._types.query_dsl.BoolQuery;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchRequest;

@RequiredArgsConstructor
public final class OpenSearchCatalogSearchRequestMapper {

  private final String productSearchIndexName;

  public SearchRequest toSearchRequest(SearchCatalogsCommand command) {
    // 1) OpenSearch BoolQuery 생성
    BoolQuery boolQuery = toBoolQuery(command);

    SearchRequest.Builder builder = new SearchRequest.Builder()
        .index(productSearchIndexName)
        .query(Query.of(q -> q.bool(boolQuery)))
        .from(CatalogSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()))
        .size(CatalogSearchPageSupport.resolveLimit(command.getLimit()) + 1);

    // 2) 정렬 조건 적용
    applySort(builder, command);

    return builder.build();
  }

  private BoolQuery toBoolQuery(SearchCatalogsCommand command) {
    BoolQuery.Builder bool = new BoolQuery.Builder();

    // 1) 검색 노출 상품만 조회
    bool.filter(Query.of(q -> q.term(t -> t
        .field(CommerceCatalogSearchDdbSchema.FIELD_SEARCHABLE)
        .value(FieldValue.of(true))
    )));

    // 2) 판매 중 상품만 조회
    bool.filter(Query.of(q -> q.term(t -> t
        .field(CommerceCatalogSearchDdbSchema.FIELD_STATUS)
        .value(FieldValue.of(CommerceCatalogSearchDdbExpressions.statusOnSale()))
    )));

    // 3) 제목 검색 조건 적용
    if (CatalogSearchPageSupport.hasText(command.getTitle())) {
      bool.must(Query.of(q -> q.match(m -> m
          .field(CommerceCatalogSearchDdbSchema.FIELD_TITLE)
          .query(FieldValue.of(command.getTitle()))
      )));
    }

    // 4) 카테고리 필터 적용
    if (command.getCategory() != null) {
      bool.filter(Query.of(q -> q.term(t -> t
          .field(CommerceCatalogSearchDdbSchema.FIELD_CATEGORY)
          .value(FieldValue.of(command.getCategory()))
      )));
    }

    // 5) 태그 필터 적용
    if (command.getTags() != null && !command.getTags().isEmpty()) {
      List<FieldValue> tagCodes = command.getTags().stream()
          .map(CatalogTag::getCode)
          .map(FieldValue::of)
          .toList();

      bool.filter(Query.of(q -> q.terms(t -> t
          .field(CommerceCatalogSearchDdbSchema.FIELD_TAGS)
          .terms(v -> v.value(tagCodes))
      )));
    }

    // 6) 가격 범위 필터 적용
    if (command.getMinPrice() != null || command.getMaxPrice() != null) {
      bool.filter(Query.of(q -> q.range(r -> {
        r.field(CommerceCatalogSearchDdbSchema.FIELD_PRICE);

        if (command.getMinPrice() != null) {
          r.gte(JsonData.of(command.getMinPrice()));
        }

        if (command.getMaxPrice() != null) {
          r.lte(JsonData.of(command.getMaxPrice()));
        }

        return r;
      })));
    }

    return bool.build();
  }

  private void applySort(SearchRequest.Builder builder, SearchCatalogsCommand command) {
    String sort = command.getSort();

    // 1) 관련도순 정렬
    if (CommerceCatalogSearchDdbExpressions.sortRelevance().equals(sort)) {
      builder.sort(s -> s.score(sc -> sc.order(SortOrder.Desc)));
      builder.sort(s -> s.field(f -> f
          .field(CommerceCatalogSearchDdbSchema.FIELD_SEARCH_BOOST_SCORE)
          .order(SortOrder.Desc)
      ));
      return;
    }

    // 2) 최신순 정렬
    if (CommerceCatalogSearchDdbExpressions.sortLatest().equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(CommerceCatalogSearchDdbSchema.FIELD_CREATED_AT)
          .order(SortOrder.Desc)
      ));
      return;
    }

    // 3) 낮은 가격순 정렬
    if (CommerceCatalogSearchDdbExpressions.sortPriceAsc().equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(CommerceCatalogSearchDdbSchema.FIELD_PRICE)
          .order(SortOrder.Asc)
      ));
      return;
    }

    // 4) 높은 가격순 정렬
    if (CommerceCatalogSearchDdbExpressions.sortPriceDesc().equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(CommerceCatalogSearchDdbSchema.FIELD_PRICE)
          .order(SortOrder.Desc)
      ));
      return;
    }

    // 5) 기본 정렬은 관련도순
    builder.sort(s -> s.score(sc -> sc.order(SortOrder.Desc)));
  }

  public String getProductSearchIndexName() {
    return productSearchIndexName;
  }
}
