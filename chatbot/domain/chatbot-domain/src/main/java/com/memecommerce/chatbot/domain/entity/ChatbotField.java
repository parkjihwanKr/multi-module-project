package com.memecommerce.chatbot.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatbotField {
  ID("id"), SOURCE_ID("sourceId"), DESCRIPTION("description"), PRICE("price"),
  THUMBNAIL_IMAGE_KEY("thumbnailImageKey"), DETAIL_PATH("detailPath"), ANSWER("answer"), KIND("kind"),
  PRODUCTS("products"), SOURCES("sources"), CATALOG_IDS("catalogIds"),
  MESSAGE("message"), MODE("mode"), SOURCE_TYPE("sourceType"), CATEGORY("category"),
  TAGS("tags"), COLORS("colors"), SIZES("sizes"), CATALOG_ID("catalogId"),
  STATUS("status"), TITLE("title"), METADATA_ATTRIBUTES("metadataAttributes");

  private final String code;
}
