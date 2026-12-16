package com.memecommerce.commerce.catalog.infra.export.constants;

import com.memecommerce.commerce.catalog.infra.export.schema.ChatbotCatalogDdbSchema;
import java.util.Arrays;
import java.util.stream.Collectors;

public final class ChatbotCatalogDdbExpressions {
  private ChatbotCatalogDdbExpressions() {}

  public static final String PROJECTION_CANDIDATE = Arrays.stream(ChatbotCatalogDdbSchema.values())
      .map(ChatbotCatalogDdbTokens::name).collect(Collectors.joining(", "));
}
