package com.memecommerce.product.infra.stream.event;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.infra.stream.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.stream.event.usecase.command.RegisterProductSaleScheduleCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

class ProductSaleScheduleRegistrationServiceImplV1Test {

  @Test
  void publishesStartImmediatelyWhenRegistrationIsDelayedWithinSaleWindow() {
    Instant saleStartAt = Instant.parse("2026-07-29T00:00:00Z");
    Instant saleEndAt = Instant.parse("2026-08-06T23:59:59Z");
    DynamoDbClient dynamoDbClient = mock(DynamoDbClient.class);
    SchedulerClient schedulerClient = mock(SchedulerClient.class);
    SqsClient sqsClient = mock(SqsClient.class);
    when(dynamoDbClient.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of(
            "saleStartAt", AttributeValue.fromN(Long.toString(saleStartAt.toEpochMilli())),
            "saleEndAt", AttributeValue.fromN(Long.toString(saleEndAt.toEpochMilli()))))
        .build());

    ProductSaleScheduleRegistrationServiceImplV1 service =
        new ProductSaleScheduleRegistrationServiceImplV1(
            new ProductSaleScheduleDdbAdapterV1(dynamoDbClient, "products"),
            schedulerClient,
            JsonMapperFactory.defaultMapper(),
            new SqsEventPublisher(sqsClient, JsonMapperFactory.defaultMapper()),
            "queue-arn",
            "queue-url",
            "role-arn",
            "group",
            Clock.fixed(Instant.parse("2026-07-29T00:05:00Z"), ZoneOffset.UTC));

    service.register(RegisterProductSaleScheduleCommand.of("product-1"));

    ArgumentCaptor<SendMessageRequest> messageCaptor = ArgumentCaptor.forClass(SendMessageRequest.class);
    verify(sqsClient).sendMessage(messageCaptor.capture());
    assertTrue(messageCaptor.getValue().messageBody().contains("\"action\":\"START\""));

    ArgumentCaptor<CreateScheduleRequest> scheduleCaptor =
        ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(schedulerClient).createSchedule(scheduleCaptor.capture());
    assertTrue(scheduleCaptor.getValue().scheduleExpression().contains("2026-08-06T23:59:59"));
  }
}
