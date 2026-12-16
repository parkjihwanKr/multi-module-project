package com.memecommerce.commerce.catalog.adatpers.lambda.schedule.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.commerce.catalog.contract.app.CommerceCatalogSaleScheduleApplicationServiceV1;
import com.memecommerce.commerce.catalog.contract.usecase.request.ProcessCommerceCatalogSaleScheduleRequest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CommerceCatalogSaleScheduleHandlerTest {
  private CommerceCatalogSaleScheduleApplicationServiceV1 applicationService;
  private CommerceCatalogSaleScheduleHandler handler;

  @BeforeEach
  void setUp() {
    applicationService = mock(CommerceCatalogSaleScheduleApplicationServiceV1.class);
    handler = new CommerceCatalogSaleScheduleHandler(applicationService);
  }

  @Test
  void constructor_rejectsNullApplicationService() {
    assertThrows(NullPointerException.class, () -> new CommerceCatalogSaleScheduleHandler(null));
  }

  @Test
  void handleRequest_emptyEvent_returnsNoFailuresWithoutCallingService() {
    assertEquals(List.of(), handler.handleRequest(null, null).getBatchItemFailures());

    SQSEvent emptyEvent = new SQSEvent();
    emptyEvent.setRecords(List.of());
    assertEquals(List.of(), handler.handleRequest(emptyEvent, null).getBatchItemFailures());
    verify(applicationService, never()).process(any());
  }

  @Test
  void handleRequest_validMessages_convertsEveryMessageAndProcessesThem() {
    SQSBatchResponse response = handler.handleRequest(event(
        message("message-1", payload("PRODUCT", "product-1", "START")),
        message("message-2", payload("EMOJI", "emoji-1", "END"))), null);

    assertEquals(List.of(), response.getBatchItemFailures());
    ArgumentCaptor<ProcessCommerceCatalogSaleScheduleRequest> captor =
        ArgumentCaptor.forClass(ProcessCommerceCatalogSaleScheduleRequest.class);
    verify(applicationService, org.mockito.Mockito.times(2)).process(captor.capture());
    List<ProcessCommerceCatalogSaleScheduleRequest> requests = captor.getAllValues();
    assertRequest(requests.get(0), "PRODUCT", "product-1", "START");
    assertRequest(requests.get(1), "EMOJI", "emoji-1", "END");
  }

  @Test
  void handleRequest_invalidOrFailedMessage_returnsOnlyThoseMessageIdsAndContinues() {
    doThrow(new IllegalStateException("downstream failure"))
        .when(applicationService).process(any(ProcessCommerceCatalogSaleScheduleRequest.class));
    Context context = mock(Context.class);
    LambdaLogger logger = mock(LambdaLogger.class);
    org.mockito.Mockito.when(context.getLogger()).thenReturn(logger);

    SQSBatchResponse response = handler.handleRequest(event(
        message("invalid-json", "not-json"),
        message("service-failure", payload("PRODUCT", "product-1", "START")),
        null), context);

    assertEquals(List.of("invalid-json", "service-failure"), response.getBatchItemFailures().stream()
        .map(SQSBatchResponse.BatchItemFailure::getItemIdentifier).toList());
    verify(applicationService).process(any(ProcessCommerceCatalogSaleScheduleRequest.class));
    verify(logger, org.mockito.Mockito.times(2)).log(org.mockito.ArgumentMatchers.contains("failed messageId="));
  }

  private void assertRequest(ProcessCommerceCatalogSaleScheduleRequest request, String type, String id, String action) {
    assertEquals(type, request.getSourceType());
    assertEquals(id, request.getSourceId());
    assertEquals(action, request.getAction());
    assertEquals(Instant.parse("2026-08-21T00:00:00Z"), request.getSaleStartAt());
    assertEquals(Instant.parse("2026-08-31T23:59:59Z"), request.getSaleEndAt());
  }

  private SQSEvent event(SQSEvent.SQSMessage... messages) {
    SQSEvent event = new SQSEvent();
    event.setRecords(java.util.Arrays.asList(messages));
    return event;
  }

  private SQSEvent.SQSMessage message(String id, String body) {
    SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
    message.setMessageId(id);
    message.setBody(body);
    message.setAttributes(Map.of("ApproximateReceiveCount", "2"));
    return message;
  }

  private String payload(String sourceType, String sourceId, String action) {
    return "{\"sourceType\":\"" + sourceType + "\",\"sourceId\":\"" + sourceId
        + "\",\"action\":\"" + action
        + "\",\"saleStartAt\":\"2026-08-21T00:00:00Z\",\"saleEndAt\":\"2026-08-31T23:59:59Z\"}";
  }
}
