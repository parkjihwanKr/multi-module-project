package com.memecommerce.order.infra.factory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.order.infra.service.OrderQueueServiceImplV1;
import com.memecommerce.order.port.service.OrderQueueServiceV1;
import java.util.Optional;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

public final class OrderQueueServiceFactory {

  private static final String ENV_QUEUE_URL = "ORDER_QUEUE_URL";
  private static final String ENV_AWS_REGION = "AWS_REGION";

  private static volatile OrderQueueServiceV1 SINGLETON;

  private OrderQueueServiceFactory() {}

  public static OrderQueueServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (OrderQueueServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = buildFromEnv();
        }
      }
    }
    return SINGLETON;
  }

  private static OrderQueueServiceV1 buildFromEnv() {
    String queueUrl = Optional.ofNullable(System.getenv(ENV_QUEUE_URL))
        .orElseThrow(() -> new IllegalStateException(ENV_QUEUE_URL + " is required"));

    String regionStr = Optional.ofNullable(System.getenv(ENV_AWS_REGION))
        .orElseThrow(() -> new IllegalStateException(ENV_AWS_REGION + " is required"));

    SqsClient sqs = SqsClient.builder()
        .region(Region.of(regionStr))
        .build();

    ObjectMapper om = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    return new OrderQueueServiceImplV1(sqs, queueUrl, om);
  }
}
