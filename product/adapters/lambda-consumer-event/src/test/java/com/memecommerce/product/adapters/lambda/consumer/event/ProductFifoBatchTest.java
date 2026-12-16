package com.memecommerce.product.adapters.lambda.consumer.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductFifoBatchTest {
  @Test
  void failedMessageAndFollowingMessagesAreRetriedWithoutFurtherConsumption() {
    List<String> consumed = new ArrayList<>();
    var handler = new ProductConsumerEventHandler(message -> {
      consumed.add(message.productId());
      if ("second".equals(message.productId())) throw new IllegalStateException("failure");
    });
    var event = new SQSEvent();
    event.setRecords(List.of(message("first"), message("second"), message("third")));
    var result = handler.handleRequest(event, null);
    assertEquals(List.of("first", "second"), consumed);
    assertEquals(List.of("second", "third"), result.getBatchItemFailures().stream()
        .map(failure -> failure.getItemIdentifier()).toList());
  }

  @Test
  void successfulBatchAcknowledgesAllMessages() {
    List<String> consumed = new ArrayList<>();
    var handler = new ProductConsumerEventHandler(message -> consumed.add(message.productId()));
    var event = new SQSEvent();
    event.setRecords(List.of(message("first"), message("second")));
    assertEquals(List.of(), handler.handleRequest(event, null).getBatchItemFailures());
    assertEquals(List.of("first", "second"), consumed);
  }

  private static SQSEvent.SQSMessage message(String id) {
    var message = new SQSEvent.SQSMessage();
    message.setMessageId(id);
    message.setBody("{\"type\":\"PRODUCT\",\"eventType\":\"CREATED\",\"outboxId\":\"" + id
        + "\",\"productId\":\"" + id + "\",\"userSub\":\"owner\",\"productName\":\"product\",\"ownerNickname\":\"owner\"}");
    return message;
  }
}
