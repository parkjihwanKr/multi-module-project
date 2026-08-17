package com.memecommerce.commerce.catalog.infra.search.ddb.constants;

import com.memecommerce.commerce.catalog.infra.search.ddb.schema.CommerceCatalogSearchDdbSchema;
import java.util.List;
import java.util.StringJoiner;

public final class CommerceCatalogSearchDdbExpressions {

  private CommerceCatalogSearchDdbExpressions() {
  }

  public static String statusOnSale() {
    return CommerceCatalogSearchDdbTokens.STATUS_ON_SALE;
  }

  public static String sortRelevance() {
    return CommerceCatalogSearchDdbTokens.SORT_RELEVANCE;
  }

  public static String sortLatest() {
    return CommerceCatalogSearchDdbTokens.SORT_LATEST;
  }

  public static String sortPriceAsc() {
    return CommerceCatalogSearchDdbTokens.SORT_PRICE_ASC;
  }

  public static String sortPriceDesc() {
    return CommerceCatalogSearchDdbTokens.SORT_PRICE_DESC;
  }

  public static String searchableFilter() {
    return CommerceCatalogSearchDdbSchema.FIELD_SEARCHABLE
        + ":"
        + CommerceCatalogSearchDdbTokens.FILTER_TRUE;
  }

  public static String statusFilter(String status) {
    return quotedEquals(CommerceCatalogSearchDdbSchema.FIELD_STATUS, status);
  }

  public static String categoryFilter(String category) {
    return quotedEquals(CommerceCatalogSearchDdbSchema.FIELD_CATEGORY, category);
  }

  public static String tagFilter(String tag) {
    return quotedEquals(CommerceCatalogSearchDdbSchema.FIELD_TAGS, tag);
  }

  public static String tagAnyOfFilter(List<String> tagFilters) {
    if (tagFilters == null || tagFilters.isEmpty()) {
      return "";
    }
    return "(" + String.join(CommerceCatalogSearchDdbTokens.FILTER_OR, tagFilters) + ")";
  }

  public static String minPriceFilter(Object minPrice) {
    return CommerceCatalogSearchDdbSchema.FIELD_PRICE + " >= " + minPrice;
  }

  public static String maxPriceFilter(Object maxPrice) {
    return CommerceCatalogSearchDdbSchema.FIELD_PRICE + " <= " + maxPrice;
  }

  public static String andFilters(List<String> filters) {
    StringJoiner joiner = new StringJoiner(CommerceCatalogSearchDdbTokens.FILTER_AND);
    for (String filter : filters) {
      if (filter != null && !filter.isBlank()) {
        joiner.add(filter);
      }
    }
    return joiner.toString();
  }

  private static String quotedEquals(String field, String value) {
    return field
        + ":"
        + CommerceCatalogSearchDdbTokens.FILTER_QUOTE
        + value
        + CommerceCatalogSearchDdbTokens.FILTER_QUOTE;
  }
}
