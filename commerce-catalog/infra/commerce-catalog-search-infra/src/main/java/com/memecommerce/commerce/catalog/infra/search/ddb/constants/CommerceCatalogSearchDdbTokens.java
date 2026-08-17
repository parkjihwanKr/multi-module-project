package com.memecommerce.commerce.catalog.infra.search.ddb.constants;

final class CommerceCatalogSearchDdbTokens {

  private CommerceCatalogSearchDdbTokens() {
  }

  static final String FILTER_AND = " AND ";
  static final String FILTER_OR = " OR ";
  static final String FILTER_TRUE = "true";
  static final String FILTER_QUOTE = "'";
  static final String STATUS_ON_SALE = "ON_SALE";
  static final String SORT_RELEVANCE = "RELEVANCE";
  static final String SORT_LATEST = "LATEST";
  static final String SORT_PRICE_ASC = "PRICE_ASC";
  static final String SORT_PRICE_DESC = "PRICE_DESC";
}
