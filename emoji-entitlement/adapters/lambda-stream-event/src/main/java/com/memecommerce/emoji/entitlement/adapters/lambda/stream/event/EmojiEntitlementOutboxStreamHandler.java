package com.memecommerce.emoji.entitlement.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.emoji.entitlement.adapters.lambda.stream.event.converter.EmojiEntitlementOutboxStreamConverter;
import com.memecommerce.emoji.entitlement.port.stream.event.service.EmojiEntitlementOutboxStreamProcessorServiceV1;
import com.memecommerce.emoji.entitlement.wiring.stream.event.EmojiEntitlementStreamEventWiring;

public class EmojiEntitlementOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {
  private final EmojiEntitlementOutboxStreamProcessorServiceV1 streamProcessorService;

  public EmojiEntitlementOutboxStreamHandler() {
    this(EmojiEntitlementStreamEventWiring.streamProcessorService());
  }

  public EmojiEntitlementOutboxStreamHandler(
      EmojiEntitlementOutboxStreamProcessorServiceV1 streamProcessorService) {
    if (streamProcessorService == null) {
      throw new IllegalArgumentException("streamProcessorService is required");
    }
    this.streamProcessorService = streamProcessorService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return null;
    }

    streamProcessorService.publishToQueue(EmojiEntitlementOutboxStreamConverter.toMessages(event));
    return null;
  }
}
