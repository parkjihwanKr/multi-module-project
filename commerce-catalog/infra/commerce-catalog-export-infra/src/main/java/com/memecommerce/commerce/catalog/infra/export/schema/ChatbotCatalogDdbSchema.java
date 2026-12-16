package com.memecommerce.commerce.catalog.infra.export.schema;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatbotCatalogDdbSchema {
  ID("id"), STATUS("status"), SEARCHABLE("searchable"), SOURCE_TYPE("sourceType"), SOURCE_ID("sourceId"),
  PRICE("price"), NAME("name"), DESCRIPTION("description"), THUMBNAIL_IMAGE_KEY("thumbnailImageKey"),
  CATEGORY("category"), TAGS("tags"), COLOR("color"), SIZE("size"), SEARCH_BOOST_SCORE("searchBoostScore");

  private final String field;
}
