package com.memecommerce.chatbot.adapters.lambda;

import com.amazonaws.services.lambda.runtime.*;
import com.amazonaws.services.lambda.runtime.events.*;
import com.memecommerce.chatbot.contract.ChatbotIndexApplicationServiceV1;
import com.memecommerce.chatbot.wiring.ChatbotWiring;
import com.memecommerce.common.error.exception.BusinessException;
import java.util.*;
import java.util.Objects;

/** 최신 공개 카탈로그를 S3 원문·메타데이터로 저장한다. */
public final class ConsumeChatbotCatalogIndexHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final ChatbotIndexApplicationServiceV1 applicationService;

  public ConsumeChatbotCatalogIndexHandler() {
    this(ChatbotWiring.indexApplication());
  }

  public ConsumeChatbotCatalogIndexHandler(ChatbotIndexApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    for (var record : event.getRecords()) {
      try {
        applicationService.index(record.getBody());
      } catch (BusinessException exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
      } catch (Exception exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
      }
    }
    return new SQSBatchResponse(failures);
  }
}
