package com.memecommerce.payment.wiring.event.export;

import com.memecommerce.payment.infra.event.export.repository.PaymentOutboundDdbAdapterV1;
import com.memecommerce.payment.infra.event.export.service.PaymentEventOutboundPortImplV1;
import com.memecommerce.payment.infra.event.export.validator.PaymentEventOutboundValidator;
import com.memecommerce.payment.port.event.export.service.PaymentEventOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentEventExportWiring {
  private PaymentEventExportWiring() {}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
                      .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
                      .orElse("memeowhub-payments-outbox"));
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<PaymentEventOutboundPortV1> cachedEventOutboundPort =
      new LazyWiring<>(PaymentEventExportWiring.class);
  private static final LazyWiring<PaymentOutboundDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(PaymentEventExportWiring.class);
  private static final LazyWiring<PaymentEventOutboundValidator> cachedValidator =
      new LazyWiring<>(PaymentEventExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PaymentEventOutboundPortV1 eventOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedEventOutboundPort.get(
        () -> new PaymentEventOutboundPortImplV1(clock(), adapter(dynamoDbClient)));
  }

  public static PaymentOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> new PaymentOutboundDdbAdapterV1(dynamoDbClient, ENV_TABLE, ENV_OUT_BOX, validator()));
  }

  private static PaymentEventOutboundValidator validator() {
    return cachedValidator.get(() -> new PaymentEventOutboundValidator());
  }
}
