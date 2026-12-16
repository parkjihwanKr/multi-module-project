package com.memecommerce.file.adapters.event.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Map;

public final class FileOutboxConsumeConverter {

  private static final ObjectMapper OM = JsonMapperFactory.externalApiMapper();

  private FileOutboxConsumeConverter() {}

  public static FileOutboxQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null) {
      throw new IllegalArgumentException("record is required");
    }

    String body = record.getBody();
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is blank");
    }

    try {
      JsonNode node = OM.readTree(body);
      String outboxId = requiredText(node, "outboxId");
      String fileId = text(node, "fileId");
      String eventType = firstText(node, "eventType", "type");
      if (eventType == null || eventType.isBlank()) {
        throw new IllegalArgumentException("SQS eventType is required");
      }

      Map<String, Object> payload =
          node.hasNonNull("payload")
              ? OM.convertValue(node.get("payload"), new TypeReference<Map<String, Object>>() {})
              : Map.of();
      return FileOutboxQueueMessage.of(outboxId, fileId, eventType, text(node, "reason"), payload);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse SQS body: " + safeSnippet(body), e);
    }
  }

  private static String requiredText(JsonNode node, String field) {
    String value = text(node, field);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("SQS " + field + " is required");
    }
    return value;
  }

  private static String firstText(JsonNode node, String... fields) {
    for (String field : fields) {
      String value = text(node, field);
      if (value != null && !value.isBlank()) return value;
    }
    return null;
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node == null ? null : node.get(field);
    return value == null || value.isNull() ? null : value.asText();
  }

  private static String safeSnippet(String body) {
    int max = Math.min(body.length(), 200);
    return body.substring(0, max);
  }
}
