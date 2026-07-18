package com.memecommerce.product.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.contract.app.ProductSaleScheduleApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductSaleScheduleMessage;
import com.memecommerce.product.wiring.consumer.event.ProductConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ProductSaleScheduleConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private static final ObjectMapper OBJECT_MAPPER = JsonMapperFactory.defaultMapper();
  private final ProductSaleScheduleApplicationServiceV1 applicationService;

  public ProductSaleScheduleConsumerHandler() {
    this(ProductConsumerEventWiring.saleScheduleApplicationService());
  }

  public ProductSaleScheduleConsumerHandler(ProductSaleScheduleApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;
      try {
        applicationService.consume(
            OBJECT_MAPPER.readValue(record.getBody(), ProductSaleScheduleMessage.class));
      } catch (Exception e) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
      }
    }
    return new SQSBatchResponse(failures);
  }
}
