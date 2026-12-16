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
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<ConfirmProductOrderReceiptServiceV1> cachedService =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<ConfirmProductOrderReceiptDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<ConfirmProductOrderReceiptValidator> cachedValidator =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<CompleteProductOrderServiceV1> cachedCompleteService =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<CompleteProductOrderDdbAdapterV1> cachedCompleteAdapter =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<CompleteProductOrderValidator> cachedCompleteValidator =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<DeliveryTrackingOutboundPort> cachedDeliveryTrackingPort =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<AutoConfirmCompletedOrderServiceV1> cachedAutoConfirmService =
      new LazyWiring<>(OrderDeliveryWiring.class);
  private static final LazyWiring<AutoConfirmCompletedOrderDdbAdapterV1> cachedAutoConfirmAdapter =
      new LazyWiring<>(OrderDeliveryWiring.class);

  private OrderDeliveryWiring() {}

  public static ConfirmProductOrderReceiptServiceV1 confirmReceiptService() {
    return cachedService.get(
        () -> new ConfirmProductOrderReceiptServiceImplV1(UTC_CLOCK, adapter()));
  }

  public static CompleteProductOrderServiceV1 completeProductOrderService() {
    return cachedCompleteService.get(
        () ->
            new CompleteProductOrderServiceImplV1(
                UTC_CLOCK, completeAdapter(), deliveryTrackingPort()));
  }

  public static AutoConfirmCompletedOrderServiceV1 autoConfirmCompletedOrderService() {
    return cachedAutoConfirmService.get(
        () -> new AutoConfirmCompletedOrderServiceImplV1(UTC_CLOCK, autoConfirmAdapter()));
  }

  private static ConfirmProductOrderReceiptDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () -> new ConfirmProductOrderReceiptDdbAdapterV1(ddbClient(), ORDERS_TABLE, validator()));
  }

  private static ConfirmProductOrderReceiptValidator validator() {
    return cachedValidator.get(() -> new ConfirmProductOrderReceiptValidator());
  }

  private static CompleteProductOrderDdbAdapterV1 completeAdapter() {
    return cachedCompleteAdapter.get(
        () ->
            new CompleteProductOrderDdbAdapterV1(
                ddbClient(), ORDERS_TABLE, ORDER_OUTBOX_TABLE, completeValidator()));
  }

  private static CompleteProductOrderValidator completeValidator() {
    return cachedCompleteValidator.get(() -> new CompleteProductOrderValidator());
  }

  private static DeliveryTrackingOutboundPort deliveryTrackingPort() {
    return cachedDeliveryTrackingPort.get(
        () ->
            new SweetTrackerDeliveryTrackingAdapterV1(
                HttpClient.newHttpClient(),
                JsonMapperFactory.externalApiMapper(),
                SWEET_TRACKER_BASE_URL,
                SWEET_TRACKER_API_KEY));
  }

  private static AutoConfirmCompletedOrderDdbAdapterV1 autoConfirmAdapter() {
    return cachedAutoConfirmAdapter.get(
        () -> new AutoConfirmCompletedOrderDdbAdapterV1(ddbClient(), ORDERS_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
