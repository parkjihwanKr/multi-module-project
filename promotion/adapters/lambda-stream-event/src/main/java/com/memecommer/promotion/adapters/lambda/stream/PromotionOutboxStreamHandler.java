package com.memecommer.promotion.adapters.lambda.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommer.promotion.adapters.lambda.stream.converter.PromotionOutboxStreamCommandConverter;
import com.memecommerce.promotion.port.stream.event.service.PromotionStreamEventServiceV1;
import com.memecommerce.promotion.port.stream.event.usecase.command.PublishPromotionOutboxToQueueCommand;
import com.memecommerce.promotion.wiring.stream.event.PromotionStreamEventWiring;

public class PromotionOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final PromotionStreamEventServiceV1 streamEventService;

  public PromotionOutboxStreamHandler(){
    this(PromotionStreamEventWiring.streamEventService());
  }

  public PromotionOutboxStreamHandler(PromotionStreamEventServiceV1 streamEventService){
    this.streamEventService = streamEventService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishPromotionOutboxToQueueCommand command =
          PromotionOutboxStreamCommandConverter.toCommand(event);
      if (command.records() == null || command.records().isEmpty()) {
        return null;
      }

      streamEventService.publishToQueue(command);
      return null;
    } catch (Exception e) {
      if (context != null) {
        context.getLogger().log("PromotionOutboxStreamHandler failed: " + e.getMessage());
      }
      throw e;
    }
  }
}
