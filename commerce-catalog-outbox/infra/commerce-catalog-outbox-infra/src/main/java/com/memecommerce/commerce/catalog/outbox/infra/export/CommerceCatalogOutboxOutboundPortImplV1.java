package com.memecommerce.commerce.catalog.outbox.infra.export;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.domain.entity.CommerceCatalogOutbox;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogOutboxOutboundPortImplV1 implements
    CommerceCatalogOutboxOutboundPortV1 {

  private final ObjectMapper OM;

  @Override
  public String serialize(SerializeProductCatalogCommand payload) {
    try {
      return OM.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(
          "ProductCatalogPayload 직렬화에 실패했습니다.",
          e
      );
    }
  }

  @Override
  public SerializeProductCatalogCommand deserialize(String payloadToJson) {
    if (payloadToJson == null || payloadToJson.isBlank()) {
      throw new IllegalArgumentException(
          "역직렬화할 ProductCatalogPayload는 필수입니다."
      );
    }

    try {
      JsonNode rootNode = OM.readTree(payloadToJson);

      if (rootNode == null || !rootNode.isObject()) {
        throw new IllegalArgumentException(
            "ProductCatalogPayload는 JSON 객체 형식이어야 합니다."
        );
      }

      return SerializeProductCatalogCommand.withImageKeyList(SerializeProductCatalogCommand.of(
          textValue(rootNode, "id"),
          textValue(rootNode, "name"),
          textValue(rootNode, "description"),
          textValue(rootNode, "price"),
          optionCodes(rootNode, "color"),
          optionCodes(rootNode, "size"),
          textValue(rootNode, "ownerSub"),
          textValue(rootNode, "ownerNickname"),
          textValue(rootNode, "coverImageKey"),
          stringListValue(rootNode, "tags"),
          booleanValue(rootNode, "searchable"),
          longValue(rootNode, "searchBoostScore"),
          textValue(rootNode, "status"),
          textValue(rootNode, "createdAt"),
          textValue(rootNode, "saleStartAt"),
          textValue(rootNode, "saleEndAt")
      ), stringListValue(rootNode, "imageKeyList"));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(
          "ProductCatalogPayload 역직렬화에 실패했습니다.",
          e
      );
    }
  }

  @Override
  public String generateId() {
    return CommerceCatalogOutbox.generateId();
  }

  private static String textValue(JsonNode rootNode, String fieldName) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return null;
    }

    if (!fieldNode.isTextual()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 문자열 형식이어야 합니다."
      );
    }

    return fieldNode.textValue();
  }

  private static List<String> optionCodes(JsonNode root, String field) {
    JsonNode value = root.path(field);
    if (value.isMissingNode() || value.isNull()) return List.of();
    if (value.isTextual()) return List.of(value.textValue());
    if (!value.isArray()) throw new IllegalArgumentException(field + "는 문자열 배열이어야 합니다.");
    return toStringList(value, field);
  }

  private static List<String> stringListValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return Collections.emptyList();
    }

    if (!fieldNode.isArray()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 문자열 배열 형식이어야 합니다."
      );
    }

    return toStringList(fieldNode, fieldName);
  }

  private static List<String> toStringList(
      JsonNode arrayNode,
      String fieldName
  ) {
    List<String> values = new java.util.ArrayList<>(arrayNode.size());

    for (JsonNode elementNode : arrayNode) {
      if (elementNode == null
          || elementNode.isNull()
          || !elementNode.isTextual()
          || elementNode.textValue().isBlank()) {
        throw new IllegalArgumentException(
            fieldName + "에는 빈 문자열이 포함될 수 없습니다."
        );
      }

      values.add(elementNode.textValue());
    }

    return List.copyOf(values);
  }

  private static boolean booleanValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return false;
    }

    if (!fieldNode.isBoolean()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) boolean 형식이어야 합니다."
      );
    }

    return fieldNode.booleanValue();
  }

  private static Long longValue(
      JsonNode rootNode,
      String fieldName
  ) {
    JsonNode fieldNode = rootNode.get(fieldName);

    if (fieldNode == null || fieldNode.isNull()) {
      return null;
    }

    if (!fieldNode.canConvertToLong()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) Long 형식이어야 합니다."
      );
    }

    return fieldNode.longValue();
  }
}
