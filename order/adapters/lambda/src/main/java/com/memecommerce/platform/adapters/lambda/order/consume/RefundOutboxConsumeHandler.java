package com.memecommerce.platform.adapters.lambda.order.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.platform.adapters.lambda.order.converter.OrderOutboxConsumeConverter;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.ArrayList;
import java.util.List;

public class RefundOutboxConsumeHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final OrderEventApplicationServiceV1 orderEventApplicationService;

  public RefundOutboxConsumeHandler() {
    this(PlatformWiring.orderEventApplicationService());
  }

  public RefundOutboxConsumeHandler(OrderEventApplicationServiceV1 orderEventApplicationService) {
    if (orderEventApplicationService == null)
      throw new IllegalArgumentException("OrderEventApplicationService is required");
    this.orderEventApplicationService = orderEventApplicationService;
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
    context.getLogger().log("OrderOutboxConsumer: records=" + event.getRecords().size());

    // 4) 레코드 단위 처리 (partial failure 지원을 위해 messageId 단위로 성공/실패를 구분)
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        // record -> cmd(단건)
        ConsumeOrderOutboxRequest cmd = OrderOutboxConsumeConverter.toCommand(event);

        // 비즈니스 처리 위임
        orderEventApplicationService.consumeRefund(cmd);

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
