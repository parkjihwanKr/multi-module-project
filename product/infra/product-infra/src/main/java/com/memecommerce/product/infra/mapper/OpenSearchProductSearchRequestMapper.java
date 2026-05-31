package com.memecommerce.product.infra.mapper;

import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_CATEGORY;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_CREATED_AT;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_PRICE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_SEARCHABLE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_SEARCH_BOOST_SCORE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_STATUS;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_TAGS;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.FIELD_TITLE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.SORT_LATEST;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.SORT_PRICE_ASC;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.SORT_PRICE_DESC;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.SORT_RELEVANCE;
import static com.memecommerce.product.infra.constants.ProductSearchConstants.STATUS_ON_SALE;

import com.memecommerce.product.domain.entity.ProductTag;
import com.memecommerce.product.infra.search.ProductSearchPageSupport;
import com.memecommerce.product.port.usecase.command.SearchProductsCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.opensearch.client.json.JsonData;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch._types.query_dsl.BoolQuery;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchRequest;

@RequiredArgsConstructor
public final class OpenSearchProductSearchRequestMapper {

  private final String productSearchIndexName;

  public SearchRequest toSearchRequest(SearchProductsCommand command) {
    // 1) OpenSearch BoolQuery 생성
    BoolQuery boolQuery = toBoolQuery(command);

    SearchRequest.Builder builder = new SearchRequest.Builder()
        .index(productSearchIndexName)
        .query(Query.of(q -> q.bool(boolQuery)))
        .from(ProductSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()))
        .size(ProductSearchPageSupport.resolveLimit(command.getLimit()) + 1);

    // 2) 정렬 조건 적용
    applySort(builder, command);

    return builder.build();
  }

  private BoolQuery toBoolQuery(SearchProductsCommand command) {
    BoolQuery.Builder bool = new BoolQuery.Builder();

    // 1) 검색 노출 상품만 조회
    bool.filter(Query.of(q -> q.term(t -> t
        .field(FIELD_SEARCHABLE)
        .value(FieldValue.of(true))
    )));

    // 2) 판매 중 상품만 조회
    bool.filter(Query.of(q -> q.term(t -> t
        .field(FIELD_STATUS)
        .value(FieldValue.of(STATUS_ON_SALE))
    )));

    // 3) 제목 검색 조건 적용
    if (ProductSearchPageSupport.hasText(command.getTitle())) {
      bool.must(Query.of(q -> q.match(m -> m
          .field(FIELD_TITLE)
          .query(FieldValue.of(command.getTitle()))
      )));
    }

    // 4) 카테고리 필터 적용
    if (command.getCategory() != null) {
      bool.filter(Query.of(q -> q.term(t -> t
          .field(FIELD_CATEGORY)
          .value(FieldValue.of(command.getCategory().getCode()))
      )));
    }

    // 5) 태그 필터 적용
    if (command.getTags() != null && !command.getTags().isEmpty()) {
      List<FieldValue> tagCodes = command.getTags().stream()
          .map(ProductTag::getCode)
          .map(FieldValue::of)
          .toList();

      bool.filter(Query.of(q -> q.terms(t -> t
          .field(FIELD_TAGS)
          .terms(v -> v.value(tagCodes))
      )));
    }

    // 6) 가격 범위 필터 적용
    if (command.getMinPrice() != null || command.getMaxPrice() != null) {
      bool.filter(Query.of(q -> q.range(r -> {
        r.field(FIELD_PRICE);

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

  private void applySort(SearchRequest.Builder builder, SearchProductsCommand command) {
    String sort = command.getSort();

    // 1) 관련도순 정렬
    if (SORT_RELEVANCE.equals(sort)) {
      builder.sort(s -> s.score(sc -> sc.order(SortOrder.Desc)));
      builder.sort(s -> s.field(f -> f
          .field(FIELD_SEARCH_BOOST_SCORE)
          .order(SortOrder.Desc)
      ));
      return;
    }

    // 2) 최신순 정렬
    if (SORT_LATEST.equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(FIELD_CREATED_AT)
          .order(SortOrder.Desc)
      ));
      return;
    }

    // 3) 낮은 가격순 정렬
    if (SORT_PRICE_ASC.equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(FIELD_PRICE)
          .order(SortOrder.Asc)
      ));
      return;
    }

    // 4) 높은 가격순 정렬
    if (SORT_PRICE_DESC.equals(sort)) {
      builder.sort(s -> s.field(f -> f
          .field(FIELD_PRICE)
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