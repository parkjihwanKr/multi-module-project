package com.memecommerce.commerce.catalog.infra.export.constants;

import com.memecommerce.commerce.catalog.infra.export.schema.ChatbotCatalogDdbSchema;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public final class ChatbotCatalogDdbTokens {
  private ChatbotCatalogDdbTokens() {}

  public static String name(ChatbotCatalogDdbSchema field) {
    return "#" + field.getField();
  }

  public static Map<String, String> names() {
    return Arrays.stream(ChatbotCatalogDdbSchema.values())
        .collect(Collectors.toUnmodifiableMap(ChatbotCatalogDdbTokens::name, ChatbotCatalogDdbSchema::getField));
  }
}
