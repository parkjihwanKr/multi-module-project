package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.ChatbotAssert;
import com.memecommerce.chatbot.domain.entity.ChatbotField;
import java.util.List;
import lombok.Getter;

@Getter
public final class ChatbotCatalogCandidate {
  private final String catalogId;
  private final String sourceId;
  private final String sourceType;
  private final String title;
  private final String description;
  private final String price;
  private final String thumbnailImageKey;
  private final String category;
  private final String status;
  private final List<String> tags;
  private final List<String> colors;
  private final List<String> sizes;

  private ChatbotCatalogCandidate(
      String catalogId,
      String sourceId,
      String sourceType,
      String title,
      String description,
      String price,
      String thumbnailImageKey,
      String category,
      String status,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    this.catalogId = ChatbotAssert.requireNonBlank(ChatbotField.CATALOG_ID, catalogId);
    this.sourceId = ChatbotAssert.requireNonBlank(ChatbotField.SOURCE_ID, sourceId);
    this.sourceType = ChatbotAssert.requireNonBlank(ChatbotField.SOURCE_TYPE, sourceType);
    this.title = ChatbotAssert.requireNonBlank(ChatbotField.TITLE, title);
    this.description = ChatbotAssert.requireNonNull(ChatbotField.DESCRIPTION, description);
    this.price = ChatbotAssert.requireNonBlank(ChatbotField.PRICE, price);
    this.thumbnailImageKey =
        ChatbotAssert.requireNonNull(ChatbotField.THUMBNAIL_IMAGE_KEY, thumbnailImageKey);
    this.category = ChatbotAssert.requireNonNull(ChatbotField.CATEGORY, category);
    this.status = ChatbotAssert.requireNonBlank(ChatbotField.STATUS, status);
    this.tags = ChatbotAssert.copyList(ChatbotField.TAGS, tags);
    this.colors = ChatbotAssert.copyList(ChatbotField.COLORS, colors);
    this.sizes = ChatbotAssert.copyList(ChatbotField.SIZES, sizes);
  }

  public static ChatbotCatalogCandidate of(
      String catalogId,
      String sourceId,
      String sourceType,
      String title,
      String description,
      String price,
      String thumbnailImageKey,
      String category,
      String status,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    return new ChatbotCatalogCandidate(
        catalogId,
        sourceId,
        sourceType,
        title,
        description,
        price,
        thumbnailImageKey,
        category,
        status,
        tags,
        colors,
        sizes);
  }
}
