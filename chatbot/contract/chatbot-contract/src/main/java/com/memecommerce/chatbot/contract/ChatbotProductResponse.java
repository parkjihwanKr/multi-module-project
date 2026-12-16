package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.ChatbotAssert;
import com.memecommerce.chatbot.domain.entity.ChatbotField;
import java.util.List;
import lombok.Getter;

@Getter
public final class ChatbotProductResponse {
  private final String id;
  private final String sourceType;
  private final String title;
  private final String price;
  private final String thumbnailImageKey;
  private final String detailPath;
  private final String category;
  private final List<String> tags;
  private final List<String> colors;
  private final List<String> sizes;

  public ChatbotProductResponse(
      String id,
      String sourceType,
      String title,
      String price,
      String thumbnailImageKey,
      String detailPath,
      String category,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    this.id = ChatbotAssert.requireNonBlank(ChatbotField.ID, id);
    this.sourceType = ChatbotAssert.requireNonBlank(ChatbotField.SOURCE_TYPE, sourceType);
    this.title = ChatbotAssert.requireNonBlank(ChatbotField.TITLE, title);
    this.price = ChatbotAssert.requireNonBlank(ChatbotField.PRICE, price);
    this.thumbnailImageKey = thumbnailImageKey == null ? "" : thumbnailImageKey;
    this.detailPath = ChatbotAssert.requireNonBlank(ChatbotField.DETAIL_PATH, detailPath);
    this.category = category == null ? "" : category;
    this.tags = ChatbotAssert.copyList(ChatbotField.TAGS, tags);
    this.colors = ChatbotAssert.copyList(ChatbotField.COLORS, colors);
    this.sizes = ChatbotAssert.copyList(ChatbotField.SIZES, sizes);
  }
}
