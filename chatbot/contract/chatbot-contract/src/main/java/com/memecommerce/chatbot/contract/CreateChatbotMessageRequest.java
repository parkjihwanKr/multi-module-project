package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.entity.ChatbotId;
import com.memecommerce.chatbot.domain.entity.ChatbotMode;
import com.memecommerce.chatbot.domain.entity.ChatbotSourceType;
import com.memecommerce.chatbot.domain.entity.ChatbotValue;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogColor;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSize;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.util.List;
import java.util.function.Function;
import lombok.Getter;

@Getter
public final class CreateChatbotMessageRequest {
  private final ChatbotId chatbotId;
  private final String message;
  private final ChatbotMode mode;
  private final String sourceType;
  private final String category;
  private final String status;
  private final List<String> tags;
  private final List<String> colors;
  private final List<String> sizes;

  private CreateChatbotMessageRequest(
      String id,
      String message,
      String mode,
      String sourceType,
      String category,
      String status,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    this.chatbotId = ChatbotId.fromCode(id);
    if (message == null
        || message.isBlank()
        || message.trim().length() > ChatbotValue.MESSAGE_LIMIT.getValue()) {
      throw new ChatbotCustomException(ChatExceptionCode.INVALID_MESSAGE);
    }
    this.message = message.trim();
    ChatbotMode requestedMode = ChatbotMode.fromCode(mode);
    this.mode = chatbotId == ChatbotId.SUPPORT ? ChatbotMode.GUIDE : requestedMode;
    this.sourceType =
        parseOptional(
            sourceType,
            value -> ChatbotSourceType.fromCode(value).getCode(),
            ChatExceptionCode.INVALID_SOURCE_TYPE);
    this.category =
        parseOptional(
            category,
            value -> CommerceCatalogCategory.fromCode(value).getCode(),
            ChatExceptionCode.INVALID_FILTER);
    this.status =
        parseOptional(
            status,
            value -> {
              CommerceCatalogStatus parsed = CommerceCatalogStatus.fromCode(value);
              if (parsed != CommerceCatalogStatus.ON_SALE
                  && parsed != CommerceCatalogStatus.COMING_SOON) {
                throw new ChatbotCustomException(ChatExceptionCode.INVALID_STATUS);
              }
              return parsed.getCode();
            },
            ChatExceptionCode.INVALID_STATUS);
    this.tags = parseList(tags, value -> CatalogTag.fromCode(value).getCode());
    this.colors = parseList(colors, value -> CommerceCatalogColor.fromCode(value).getCode());
    this.sizes = parseList(sizes, value -> CommerceCatalogSize.fromCode(value).getCode());
  }

  private static String parseOptional(
      String value, Function<String, String> parser, ChatExceptionCode code) {
    if (value == null || value.isBlank()) {
      return "";
    }
    try {
      return parser.apply(value);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(code, exception);
    }
  }

  private static List<String> parseList(List<String> values, Function<String, String> parser) {
    if (values == null) {
      return List.of();
    }
    if (values.size() > ChatbotValue.FILTER_LIMIT.getValue()) {
      throw new ChatbotCustomException(ChatExceptionCode.INVALID_FILTER);
    }
    try {
      return values.stream()
          .map(
              value -> {
                if (value == null || value.isBlank()) {
                  throw new ChatbotCustomException(ChatExceptionCode.INVALID_FILTER);
                }
                return parser.apply(value);
              })
          .distinct()
          .toList();
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INVALID_FILTER, exception);
    }
  }

  public static ChatbotCustomException invalidBody() {
    return new ChatbotCustomException(ChatExceptionCode.INVALID_BODY);
  }

  public static CreateChatbotMessageRequest of(
      String id,
      String message,
      String mode,
      String sourceType,
      String category,
      String status,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    return new CreateChatbotMessageRequest(
        id, message, mode, sourceType, category, status, tags, colors, sizes);
  }

  public static CreateChatbotMessageRequest of(
      String id,
      String message,
      String mode,
      String sourceType,
      String category,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    return of(id, message, mode, sourceType, category, "", tags, colors, sizes);
  }

  public static CreateChatbotMessageRequest of(
      String message,
      String mode,
      String sourceType,
      String category,
      List<String> tags,
      List<String> colors,
      List<String> sizes) {
    return of(
        ChatbotId.SUPPORT.getCode(), message, mode, sourceType, category, "", tags, colors, sizes);
  }
}
