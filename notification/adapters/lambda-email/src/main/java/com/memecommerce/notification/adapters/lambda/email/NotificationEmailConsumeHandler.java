package com.memecommerce.notification.adapters.lambda.email;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.notification.port.email.service.NotificationEmailApplicationServiceV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.wiring.email.NotificationEmailWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Lambda: consume-notification-emails-adapters
public final class NotificationEmailConsumeHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final NotificationEmailApplicationServiceV1 applicationService;

  public NotificationEmailConsumeHandler() {
    this(NotificationEmailWiring.applicationService());
  }

  public NotificationEmailConsumeHandler(NotificationEmailApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null) return new SQSBatchResponse(List.of());
    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      try {
        // 1) 큐 메시지에는 Outbox 식별자만 허용한다.
        if (record == null || record.getMessageId() == null || record.getMessageId().isBlank())
          throw new IllegalArgumentException("SQS 메시지 식별자가 없습니다.");

        JsonNode body = MAPPER.readTree(record.getBody());
        if (body == null || !body.isObject() || !body.path("notificationId").isTextual())
          throw new IllegalArgumentException("이메일 메시지의 notificationId는 문자열이어야 합니다.");

        // 2) 업무 처리와 예약 등록은 app 계층에 위임한다.
        applicationService.consume(
            ConsumeNotificationEmailRequest.of(body.path("notificationId").textValue()));
      } catch (BusinessException exception) {
        if (record == null || record.getMessageId() == null || record.getMessageId().isBlank()) {
          throw new IllegalArgumentException("실패 응답을 만들 수 없는 SQS 메시지입니다.", exception);
        }
        // 3) 실패 레코드만 재시도한다. 본문과 수신자 정보는 로그에 남기지 않는다.
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "이메일 예약 실패: messageId="
                      + record.getMessageId()
                      + ", errorType="
                      + exception.getClass().getSimpleName());
        }
      } catch (Exception exception) {
        if (record == null || record.getMessageId() == null || record.getMessageId().isBlank()) {
          throw new IllegalArgumentException("실패 응답을 만들 수 없는 SQS 메시지입니다.", exception);
        }
        // 3) 실패 레코드만 재시도한다. 본문과 수신자 정보는 로그에 남기지 않는다.
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "이메일 예약 실패: messageId="
                      + record.getMessageId()
                      + ", errorType="
                      + exception.getClass().getSimpleName());
        }
      }
    }
    return new SQSBatchResponse(failures);
  }
}
