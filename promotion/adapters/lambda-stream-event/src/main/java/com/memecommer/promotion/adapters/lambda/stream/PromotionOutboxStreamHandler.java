package com.memecommer.promotion.adapters.lambda.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommer.promotion.adapters.lambda.stream.converter.PromotionOutboxStreamCommandConverter;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.promotion.port.stream.event.service.PromotionStreamEventServiceV1;
import com.memecommerce.promotion.port.stream.event.usecase.command.PublishPromotionOutboxToQueueCommand;
import com.memecommerce.promotion.wiring.stream.event.PromotionStreamEventWiring;
import java.util.Objects;

public class PromotionOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final PromotionStreamEventServiceV1 applicationService;

  public PromotionOutboxStreamHandler() {
    this(PromotionStreamEventWiring.streamEventService());
  }

  public PromotionOutboxStreamHandler(PromotionStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishPromotionOutboxToQueueCommand command =
          PromotionOutboxStreamCommandConverter.toCommand(event);
      if (command.records() == null || command.records().isEmpty()) {
        return null;
      }

      applicationService.publishToQueue(command);
      return null;
    } catch (BusinessException exception) {
      if (context != null) {
        context.getLogger().log("PromotionOutboxStreamHandler failed: " + exception.getMessage());
      }
      throw exception;
    } catch (Exception exception) {
      if (context != null) {
        context.getLogger().log("PromotionOutboxStreamHandler failed: " + exception.getMessage());
      }
      throw exception;
    }
  }
}
