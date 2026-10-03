package com.memecommerce.order.wiring.delivery;

import com.memecommerce.order.infra.delivery.client.SweetTrackerDeliveryTrackingAdapterV1;
import com.memecommerce.order.infra.delivery.repository.AutoConfirmCompletedOrderDdbAdapterV1;
import com.memecommerce.order.infra.delivery.repository.CompleteProductOrderDdbAdapterV1;
import com.memecommerce.order.infra.delivery.repository.ConfirmProductOrderReceiptDdbAdapterV1;
import com.memecommerce.order.infra.delivery.service.AutoConfirmCompletedOrderServiceImplV1;
import com.memecommerce.order.infra.delivery.service.CompleteProductOrderServiceImplV1;
import com.memecommerce.order.infra.delivery.service.ConfirmProductOrderReceiptServiceImplV1;
import com.memecommerce.order.infra.delivery.validator.CompleteProductOrderValidator;
import com.memecommerce.order.infra.delivery.validator.ConfirmProductOrderReceiptValidator;
import com.memecommerce.order.port.delivery.outbound.DeliveryTrackingOutboundPort;
import com.memecommerce.order.port.delivery.service.AutoConfirmCompletedOrderServiceV1;
import com.memecommerce.order.port.delivery.service.CompleteProductOrderServiceV1;
import com.memecommerce.order.port.delivery.service.ConfirmProductOrderReceiptServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.net.http.HttpClient;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class OrderDeliveryWiring {
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String ORDER_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final String SWEET_TRACKER_BASE_URL =
      Optional.ofNullable(System.getenv("SWEET_TRACKER_BASE_URL"))
          .orElse("https://info.sweettracker.co.kr");
  private static final String SWEET_TRACKER_API_KEY = System.getenv("SWEET_TRACKER_API_KEY");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile ConfirmProductOrderReceiptServiceV1 cachedService;
  private static volatile ConfirmProductOrderReceiptDdbAdapterV1 cachedAdapter;
  private static volatile ConfirmProductOrderReceiptValidator cachedValidator;
  private static volatile CompleteProductOrderServiceV1 cachedCompleteService;
  private static volatile CompleteProductOrderDdbAdapterV1 cachedCompleteAdapter;
  private static volatile CompleteProductOrderValidator cachedCompleteValidator;
  private static volatile DeliveryTrackingOutboundPort cachedDeliveryTrackingPort;
  private static volatile AutoConfirmCompletedOrderServiceV1 cachedAutoConfirmService;
  private static volatile AutoConfirmCompletedOrderDdbAdapterV1 cachedAutoConfirmAdapter;

  private OrderDeliveryWiring() {}

  public static ConfirmProductOrderReceiptServiceV1 confirmReceiptService() {
    ConfirmProductOrderReceiptServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedService == null) {
        cachedService = new ConfirmProductOrderReceiptServiceImplV1(UTC_CLOCK, adapter());
      }
      return cachedService;
    }
  }

  public static CompleteProductOrderServiceV1 completeProductOrderService() {
    CompleteProductOrderServiceV1 local = cachedCompleteService;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedCompleteService == null) {
        cachedCompleteService =
            new CompleteProductOrderServiceImplV1(
                UTC_CLOCK, completeAdapter(), deliveryTrackingPort());
      }
      return cachedCompleteService;
    }
  }

  public static AutoConfirmCompletedOrderServiceV1 autoConfirmCompletedOrderService() {
    AutoConfirmCompletedOrderServiceV1 local = cachedAutoConfirmService;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedAutoConfirmService == null) {
        cachedAutoConfirmService =
            new AutoConfirmCompletedOrderServiceImplV1(UTC_CLOCK, autoConfirmAdapter());
      }
      return cachedAutoConfirmService;
    }
  }

  private static ConfirmProductOrderReceiptDdbAdapterV1 adapter() {
    ConfirmProductOrderReceiptDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter =
            new ConfirmProductOrderReceiptDdbAdapterV1(ddbClient(), ORDERS_TABLE, validator());
      }
      return cachedAdapter;
    }
  }

  private static ConfirmProductOrderReceiptValidator validator() {
    ConfirmProductOrderReceiptValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedValidator == null) cachedValidator = new ConfirmProductOrderReceiptValidator();
      return cachedValidator;
    }
  }

  private static CompleteProductOrderDdbAdapterV1 completeAdapter() {
    CompleteProductOrderDdbAdapterV1 local = cachedCompleteAdapter;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedCompleteAdapter == null) {
        cachedCompleteAdapter =
            new CompleteProductOrderDdbAdapterV1(
                ddbClient(), ORDERS_TABLE, ORDER_OUTBOX_TABLE, completeValidator());
      }
      return cachedCompleteAdapter;
    }
  }

  private static CompleteProductOrderValidator completeValidator() {
    CompleteProductOrderValidator local = cachedCompleteValidator;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedCompleteValidator == null)
        cachedCompleteValidator = new CompleteProductOrderValidator();
      return cachedCompleteValidator;
    }
  }

  private static DeliveryTrackingOutboundPort deliveryTrackingPort() {
    DeliveryTrackingOutboundPort local = cachedDeliveryTrackingPort;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedDeliveryTrackingPort == null) {
        cachedDeliveryTrackingPort =
            new SweetTrackerDeliveryTrackingAdapterV1(
                HttpClient.newHttpClient(),
                JsonMapperFactory.defaultMapper(),
                SWEET_TRACKER_BASE_URL,
                SWEET_TRACKER_API_KEY);
      }
      return cachedDeliveryTrackingPort;
    }
  }

  private static AutoConfirmCompletedOrderDdbAdapterV1 autoConfirmAdapter() {
    AutoConfirmCompletedOrderDdbAdapterV1 local = cachedAutoConfirmAdapter;
    if (local != null) return local;
    synchronized (OrderDeliveryWiring.class) {
      if (cachedAutoConfirmAdapter == null) {
        cachedAutoConfirmAdapter =
            new AutoConfirmCompletedOrderDdbAdapterV1(ddbClient(), ORDERS_TABLE);
      }
      return cachedAutoConfirmAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
