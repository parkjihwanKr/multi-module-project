package com.memecommerce.memeemoji.entitlement.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.memeemoji.entitlement.adapters.lambda.stream.event.converter.MemeEmojiEntitlementOutboxStreamConverter;
import com.memecommerce.memeemoji.entitlement.port.stream.event.service.MemeEmojiEntitlementOutboxStreamProcessorServiceV1;
import com.memecommerce.memeemoji.entitlement.wiring.stream.event.MemeEmojiEntitlementStreamEventWiring;

public class MemeEmojiEntitlementOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {
  private final MemeEmojiEntitlementOutboxStreamProcessorServiceV1 streamProcessorService;

  public MemeEmojiEntitlementOutboxStreamHandler() {
    this(MemeEmojiEntitlementStreamEventWiring.streamProcessorService());
  }

  public MemeEmojiEntitlementOutboxStreamHandler(
      MemeEmojiEntitlementOutboxStreamProcessorServiceV1 streamProcessorService) {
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

    streamProcessorService.publishToQueue(MemeEmojiEntitlementOutboxStreamConverter.toMessages(event));
    return null;
  }
}
