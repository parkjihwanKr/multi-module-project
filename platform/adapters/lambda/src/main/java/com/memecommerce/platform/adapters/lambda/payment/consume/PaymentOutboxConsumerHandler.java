package com.memecommerce.platform.adapters.lambda.payment.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.platform.adapters.lambda.payment.converter.PaymentOutboxConsumeConverter;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.ArrayList;
import java.util.List;

public class PaymentOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

  // private static final -> private final로 변경 : static 정적 초기화 비용 감소
  // 대신, 생성자를 두 가지 만들어서 처리해야하는 단점
  private final PaymentEventApplicationServiceV1 paymentEventApplicationService;

  public PaymentOutboxConsumerHandler() {
    this(PlatformWiring.paymentEventApplicationService());
  }

  public PaymentOutboxConsumerHandler(
      PaymentEventApplicationServiceV1 paymentEventApplicationService) {
    if (paymentEventApplicationService == null)
      throw new IllegalArgumentException("paymentEventApplicationService is required");
    this.paymentEventApplicationService = paymentEventApplicationService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {

    // 1) 처리할 레코드가 없으면 즉시 성공(ACK)
    // - 빈 failures 반환 = 전체 성공 처리
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    // 2) partial batch response:
    // - failures에 포함된 messageId만 SQS에서 재시도 대상이 됨
    List<BatchItemFailure> failures = new ArrayList<>();

    // 3) 관측성(Observability)
    context.getLogger().log("PaymentOutboxConsumer: records=" + event.getRecords().size());

    // 4) 레코드 단위 처리 (partial failure 지원을 위해 messageId 단위로 성공/실패를 구분)
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        // record -> cmd(단건)
        ConsumePaymentOutboxCommand cmd = PaymentOutboxConsumeConverter.toCommand(record);

        // 비즈니스 처리 위임
        paymentEventApplicationService.consume(cmd);

      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        context.getLogger().log(
            "FAILED messageId=" + record.getMessageId() + " err=" + e.getMessage()
        );
      }
    }

    return new SQSBatchResponse(failures);
  }
}
