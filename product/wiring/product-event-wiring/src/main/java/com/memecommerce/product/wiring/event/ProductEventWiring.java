package com.memecommerce.product.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.app.event.ProductEventApplicationServiceImplV1;
import com.memecommerce.product.contract.app.ProductEventApplicationServiceV1;
import com.memecommerce.product.infra.event.service.ProductDraftEventProcessorServiceImplV1;
import com.memecommerce.product.port.event.service.ProductDraftEventProcessorServiceV1;
import java.util.Optional;

public class ProductEventWiring {
  private ProductEventWiring(){}
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsEventPublisher;
  private static volatile ProductEventApplicationServiceV1 cachedApplicationService;
  private static volatile ProductDraftEventProcessorServiceV1 cachedDraftEventProcessorService;
  private static final String PRODUCT_DRAFT_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_DRAFT_EVENT_QUEUE_URL"))
          .orElse("product.draft-created.fifo");

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (ProductEventWiring.class) {
      if (cachedObjectMapper != null) return cachedObjectMapper;
      cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }
  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsEventPublisher;
    if (local != null) return local;

    synchronized (ProductEventWiring.class) {
      if (cachedSqsEventPublisher != null) return cachedSqsEventPublisher;
      cachedSqsEventPublisher = new SqsEventPublisher(objectMapper());
      return cachedSqsEventPublisher;
    }
  }

  public static ProductEventApplicationServiceV1 productEventApplicationService() {
    return productEventApplicationService(NotificationExportWiring.outboundPort());
  }

  public static ProductEventApplicationServiceV1 productEventApplicationService(
      NotificationOutboundPortV1 notificationOutboundPort) {
    ProductEventApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductEventWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService =
          new ProductEventApplicationServiceImplV1(
              productDraftEventProcessorService(),
              notificationOutboundPort);
      return cachedApplicationService;
    }
  }

  public static ProductDraftEventProcessorServiceV1 productDraftEventProcessorService() {
    ProductDraftEventProcessorServiceV1 local = cachedDraftEventProcessorService;
    if (local != null) return local;

    synchronized (ProductEventWiring.class) {
      if (cachedDraftEventProcessorService != null) return cachedDraftEventProcessorService;
      cachedDraftEventProcessorService =
          new ProductDraftEventProcessorServiceImplV1(
              sqsEventPublisher(),
              requireNonBlank("PRODUCT_DRAFT_EVENT_QUEUE_URL", PRODUCT_DRAFT_EVENT_QUEUE_URL));
      return cachedDraftEventProcessorService;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}
