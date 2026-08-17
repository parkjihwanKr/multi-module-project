package com.memecommerce.commerce.catalog.infra.search.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.commerce.catalog.infra.search.ddb.constants.CommerceCatalogSearchDdbExpressions;
import com.memecommerce.commerce.catalog.infra.search.ddb.schema.CommerceCatalogSearchDdbSchema;
import com.memecommerce.commerce.catalog.infra.search.doc.CatalogSearchPageSupport;
import com.memecommerce.commerce.catalog.port.search.usecase.command.SearchCatalogsCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.platform.aws.opensearch.model.request.OpenSearchRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpenSearchCatalogSearchRequestMapper {

  private final ObjectMapper objectMapper;
  private final String searchIndexName;

  public OpenSearchRequest toSearchRequest(SearchCatalogsCommand command) {
    ObjectNode body = objectMapper.createObjectNode();
    body.put("from", CatalogSearchPageSupport.resolveOpenSearchFrom(command.getNextToken()));
    body.put("size", CatalogSearchPageSupport.resolveLimit(command.getLimit()) + 1);
    body.set("query", toQuery(command));
    body.set("sort", toSort(command));

    try {
      return OpenSearchRequest.post(
          "/" + searchIndexName + "/_search",
          objectMapper.writeValueAsString(body));
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("OpenSearch 검색 요청을 직렬화할 수 없습니다.", exception);
    }
  }

  private ObjectNode toQuery(SearchCatalogsCommand command) {
    ObjectNode bool = objectMapper.createObjectNode();
    ArrayNode filter = bool.putArray("filter");
    ArrayNode must = bool.putArray("must");

    filter.add(termQuery(CommerceCatalogSearchDdbSchema.FIELD_SEARCHABLE, true));
    filter.add(termQuery(
        CommerceCatalogSearchDdbSchema.FIELD_STATUS,
        CommerceCatalogSearchDdbExpressions.statusOnSale()));

    if (CatalogSearchPageSupport.hasText(command.getTitle())) {
      ObjectNode match = objectMapper.createObjectNode();
      match.putObject("match")
          .put(CommerceCatalogSearchDdbSchema.FIELD_TITLE, command.getTitle());
      must.add(match);
    }

    if (CatalogSearchPageSupport.hasText(command.getSourceType())) {
      filter.add(termQuery(
          CommerceCatalogSearchDdbSchema.FIELD_SOURCE_TYPE, command.getSourceType()));
    }

    if (command.getCategory() != null) {
      filter.add(termQuery(CommerceCatalogSearchDdbSchema.FIELD_CATEGORY, command.getCategory()));
    }

    if (!command.getTags().isEmpty()) {
      ObjectNode terms = objectMapper.createObjectNode();
      ArrayNode tagCodes = terms.putObject("terms")
          .putArray(CommerceCatalogSearchDdbSchema.FIELD_TAGS);
      command.getTags().stream().map(CatalogTag::getCode).forEach(tagCodes::add);
      filter.add(terms);
    }

    if (command.getMinPrice() != null || command.getMaxPrice() != null) {
      ObjectNode range = objectMapper.createObjectNode();
      ObjectNode price = range.putObject("range")
          .putObject(CommerceCatalogSearchDdbSchema.FIELD_PRICE);
      if (command.getMinPrice() != null) {
        price.put("gte", command.getMinPrice());
      }
      if (command.getMaxPrice() != null) {
        price.put("lte", command.getMaxPrice());
      }
      filter.add(range);
    }

    ObjectNode query = objectMapper.createObjectNode();
    query.set("bool", bool);
    return query;
  }

  private ArrayNode toSort(SearchCatalogsCommand command) {
    ArrayNode sort = objectMapper.createArrayNode();
    String requestedSort = command.getSort();

    if (CommerceCatalogSearchDdbExpressions.sortLatest().equals(requestedSort)) {
      sort.add(fieldSort(CommerceCatalogSearchDdbSchema.FIELD_CREATED_AT, "desc"));
    } else if (CommerceCatalogSearchDdbExpressions.sortPriceAsc().equals(requestedSort)) {
      sort.add(fieldSort(CommerceCatalogSearchDdbSchema.FIELD_PRICE, "asc"));
    } else if (CommerceCatalogSearchDdbExpressions.sortPriceDesc().equals(requestedSort)) {
      sort.add(fieldSort(CommerceCatalogSearchDdbSchema.FIELD_PRICE, "desc"));
    } else {
      sort.add(fieldSort("_score", "desc"));
      sort.add(fieldSort(CommerceCatalogSearchDdbSchema.FIELD_SEARCH_BOOST_SCORE, "desc"));
    }

    // offset 기반 페이지에서 같은 정렬값의 순서를 고정한다.
    sort.add(fieldSort("_id", "asc"));
    return sort;
  }

  private ObjectNode termQuery(String field, boolean value) {
    ObjectNode term = objectMapper.createObjectNode();
    term.putObject("term").put(field, value);
    return term;
  }

  private ObjectNode termQuery(String field, String value) {
    ObjectNode term = objectMapper.createObjectNode();
    term.putObject("term").put(field, value);
    return term;
  }

  private ObjectNode fieldSort(String field, String order) {
    ObjectNode sort = objectMapper.createObjectNode();
    sort.putObject(field).put("order", order);
    return sort;
  }
}
