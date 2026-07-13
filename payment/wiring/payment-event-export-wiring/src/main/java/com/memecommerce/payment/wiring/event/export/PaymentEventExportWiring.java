package com.memecommerce.payment.wiring.event.export;

import com.memecommerce.payment.infra.event.export.repository.PaymentOutboundDdbAdapterV1;
import com.memecommerce.payment.infra.event.export.service.PaymentEventOutboundPortImplV1;
import com.memecommerce.payment.infra.event.export.validator.PaymentEventOutboundValidator;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventExportWiring {
  private PaymentEventExportWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
              .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
              .orElse("memeowhub-payments-outbox"));
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile PaymentEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile PaymentOutboundDdbAdapterV1 cachedAdapter;
  private static volatile PaymentEventOutboundValidator cachedValidator;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventOutboundPortV1 eventOutboundPort(DynamoDbClient dynamoDbClient) {
    PaymentEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new PaymentEventOutboundPortImplV1(clock(), adapter(dynamoDbClient));
      }
      return cachedEventOutboundPort;
    }
  }

  public static PaymentOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    PaymentOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new PaymentOutboundDdbAdapterV1(
            dynamoDbClient, ENV_TABLE, ENV_OUT_BOX, validator()
        );
      }
      return cachedAdapter;
    }
  }

  private static PaymentEventOutboundValidator validator() {
    PaymentEventOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PaymentEventExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PaymentEventOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
