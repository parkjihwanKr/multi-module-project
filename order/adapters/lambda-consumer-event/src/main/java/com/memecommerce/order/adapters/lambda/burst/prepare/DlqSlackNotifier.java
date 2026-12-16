package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import java.util.function.BiConsumer;
import software.amazon.awssdk.services.sns.SnsClient;

/** Delivers only SQS message metadata to the existing Amazon Q Slack notification topic. */
final class DlqSlackNotifier {
  private DlqSlackNotifier() {}

  static BiConsumer<String, Boolean> fromEnvironment() {
    String topic = System.getenv("ORDER_DLQ_SLACK_TOPIC_ARN");
    if (topic == null || topic.isBlank()) return (messageId, reconciled) -> {};
    SnsClient sns = SnsClient.builder().overrideConfiguration(config ->
        config.apiCallAttemptTimeout(Duration.ofMillis(800))
            .apiCallTimeout(Duration.ofSeconds(2))).build();
    ObjectMapper mapper = new ObjectMapper();
    return (messageId, reconciled) -> sns.publish(request ->
        request.topicArn(topic).message(notification(mapper, messageId, reconciled)));
  }

  static String notification(ObjectMapper mapper, String messageId, boolean reconciled) {
    try {
      return mapper.writeValueAsString(Map.of(
          "version", "1.0", "source", "custom", "id", messageId,
          "content", Map.of("textType", "client-markdown", "title", "Emoji order DLQ",
              "description", "SQS message ID: " + messageId + "\n"
                  + (reconciled ? "Order state reconciled." : "Reconciliation failed; message retained.")),
          "metadata", Map.of("threadId", messageId)));
    } catch (JsonProcessingException failure) {
      throw new IllegalStateException("Unable to encode DLQ notification", failure);
    }
  }
}

