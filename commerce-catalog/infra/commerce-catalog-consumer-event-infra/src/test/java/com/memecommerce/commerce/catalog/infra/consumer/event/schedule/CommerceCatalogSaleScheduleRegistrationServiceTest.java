package com.memecommerce.commerce.catalog.infra.consumer.event.schedule;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;

class CommerceCatalogSaleScheduleRegistrationServiceTest {

  @Test
  void publishesStartForAlreadyOnSaleProductToSynchronizeStock() {
    SchedulerClient scheduler = mock(SchedulerClient.class);
    SqsEventPublisher queue = mock(SqsEventPublisher.class);
    Instant now = Instant.parse("2026-11-28T00:30:00Z");
    Instant saleStart = now.minusSeconds(1800);
    Instant saleEnd = now.plusSeconds(1800);
    var service = new CommerceCatalogSaleScheduleRegistrationService(
        scheduler, new ObjectMapper(), queue, "queue-arn", "queue-url", "role-arn", "group",
        Clock.fixed(now, ZoneOffset.UTC));

    service.register("PRODUCT", "p1", saleStart, saleEnd, "ON_SALE");

    verify(queue).publish("queue-url", Map.of(
        "sourceType", "PRODUCT", "sourceId", "p1", "action", "START",
        "saleStartAt", saleStart.toString(), "saleEndAt", saleEnd.toString()));
    verify(scheduler, times(2)).createSchedule(any(CreateScheduleRequest.class));
  }
}
