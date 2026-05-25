package com.memecommerce.reaction.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.reaction.port.usecase.sqs.event.CommentReactionCleanupQueueMessage;

public final class CommentReactionCleanupConsumeConverter {

  private static final ObjectMapper OM = JsonMapperFactory.defaultAddUnknownProperties();

  private CommentReactionCleanupConsumeConverter() {}

  public static CommentReactionCleanupQueueMessage toMessage(SQSEvent.SQSMessage record) {
    if (record == null)
      throw new IllegalArgumentException("record is required");

    String body = record.getBody();
    if (body == null || body.isBlank())
      throw new IllegalArgumentException("SQS body is blank");

    try {
      return OM.readValue(body, CommentReactionCleanupQueueMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Failed to parse SQS body: " + safeSnippet(body), e);
    }
  }

  private static String safeSnippet(String body) {
    int max = Math.min(body.length(), 200);
    return body.substring(0, max);
  }
}
