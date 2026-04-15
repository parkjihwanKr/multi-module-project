package com.memecommerce.file.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;

public final class FileOutboxConsumeConverter {

  private static final ObjectMapper OM = JsonMapperFactory.defaultAddUnknownProperties();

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
      return OM.readValue(body, FileOutboxQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse SQS body: " + safeSnippet(body), e);
    }
  }

  private static String safeSnippet(String body) {
    int max = Math.min(body.length(), 200);
    return body.substring(0, max);
  }
}
