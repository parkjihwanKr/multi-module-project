package com.memecommerce.chatbot.adapters.lambda;

import com.amazonaws.services.lambda.runtime.*;
import com.amazonaws.services.lambda.runtime.events.*;
import com.memecommerce.chatbot.contract.ChatbotIndexApplicationServiceV1;
import com.memecommerce.chatbot.wiring.ChatbotWiring;
import com.memecommerce.common.error.exception.BusinessException;
import java.util.*;
import java.util.Objects;

/** 카탈로그 projection의 변경 ID를 SQS로 전달한다. */
public final class PublishChatbotCatalogIndexHandler
    implements RequestHandler<DynamodbEvent, StreamsEventResponse> {
  private final ChatbotIndexApplicationServiceV1 applicationService;

  public PublishChatbotCatalogIndexHandler() {
    this(ChatbotWiring.indexApplication());
  }

  public PublishChatbotCatalogIndexHandler(ChatbotIndexApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public StreamsEventResponse handleRequest(DynamodbEvent event, Context context) {
    List<StreamsEventResponse.BatchItemFailure> failures = new ArrayList<>();
    for (var record : event.getRecords()) {
      try {
        if ("MODIFY".equals(record.getEventName())
            && record.getDynamodb().getOldImage() != null
            && record.getDynamodb().getNewImage() != null) {
          var oldImage = record.getDynamodb().getOldImage();
          var newImage = record.getDynamodb().getNewImage();
          boolean changed =
              List.of(
                      "sourceId",
                      "sourceType",
                      "name",
                      "description",
                      "category",
                      "tags",
                      "color",
                      "size",
                      "status",
                      "searchable")
                  .stream()
                  .anyMatch(field -> !Objects.equals(oldImage.get(field), newImage.get(field)));
          if (!changed) continue;
        }
        String id = record.getDynamodb().getKeys().get("id").getS();
        applicationService.publish(List.of(id));
      } catch (BusinessException exception) {
        failures.add(
            new StreamsEventResponse.BatchItemFailure(record.getDynamodb().getSequenceNumber()));
      } catch (Exception exception) {
        failures.add(
            new StreamsEventResponse.BatchItemFailure(record.getDynamodb().getSequenceNumber()));
      }
    }
    return new StreamsEventResponse(failures);
  }
}
