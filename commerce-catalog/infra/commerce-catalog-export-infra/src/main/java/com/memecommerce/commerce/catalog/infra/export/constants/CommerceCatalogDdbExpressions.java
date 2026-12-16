package com.memecommerce.commerce.catalog.infra.export.constants;

public final class CommerceCatalogDdbExpressions {

  private CommerceCatalogDdbExpressions() {
  }

  public static final String ID_EXISTS =
      "attribute_exists(" + CommerceCatalogDdbTokens.NAME_ID + ")";

  public static final String ID_NOT_EXISTS =
      "attribute_not_exists(" + CommerceCatalogDdbTokens.NAME_ID + ")";

  public static final String TARGET_SNAPSHOT_PROJECTION = String.join(", ",
      CommerceCatalogDdbTokens.NAME_ID,
      CommerceCatalogDdbTokens.NAME_SOURCE_ID,
      CommerceCatalogDdbTokens.NAME_SOURCE_TYPE,
      CommerceCatalogDdbTokens.NAME_CATALOG_TYPE,
      CommerceCatalogDdbTokens.NAME_STATUS,
      CommerceCatalogDdbTokens.NAME_CATALOG_STATUS,
      CommerceCatalogDdbTokens.NAME_SOURCE_STATUS,
      CommerceCatalogDdbTokens.NAME_OWNER_SUB,
      CommerceCatalogDdbTokens.NAME_NAME,
      CommerceCatalogDdbTokens.NAME_DESCRIPTION,
      CommerceCatalogDdbTokens.NAME_THUMBNAIL_KEY,
      CommerceCatalogDdbTokens.NAME_PRICE);
}
