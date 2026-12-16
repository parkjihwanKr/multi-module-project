package com.memecommerce.payment.wiring.export;

import com.memecommerce.payment.infra.export.repository.PaymentDdbAdapterV1;
import com.memecommerce.payment.infra.export.service.PaymentOutboundPortImplV1;
import com.memecommerce.payment.infra.export.validator.PaymentOutboundValidator;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PaymentExportWiring {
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

  private static final LazyWiring<PaymentOutboundPortV1> cachedPaymentOutboundPort =
      new LazyWiring<>(PaymentExportWiring.class);
  private static final LazyWiring<PaymentDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(PaymentExportWiring.class);
  private static final LazyWiring<PaymentOutboundValidator> cachedValidator =
      new LazyWiring<>(PaymentExportWiring.class);

  private PaymentExportWiring() {}

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  public static PaymentOutboundPortV1 paymentOutboundPort(DynamoDbClient dynamoDbClient) {
    return new PaymentOutboundPortImplV1(
        clock(),
        new PaymentDdbAdapterV1(
            dynamoDbClient,
            ENV_TABLE,
            ENV_OUT_BOX,
            validator(),
            System.getenv("BURST_PAYMENTS_TABLE"),
            System.getenv("BURST_PAYMENTS_OUTBOX_TABLE")));
  }

  public static PaymentOutboundPortV1 paymentOutboundPort() {
    return cachedPaymentOutboundPort.get(() -> new PaymentOutboundPortImplV1(clock(), adapter()));
  }

  public static PaymentDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () ->
            new PaymentDdbAdapterV1(
                ddbClient(),
                ENV_TABLE,
                ENV_OUT_BOX,
                validator(),
                System.getenv("BURST_PAYMENTS_TABLE"),
                System.getenv("BURST_PAYMENTS_OUTBOX_TABLE")));
  }

  public static PaymentOutboundValidator validator() {
    return cachedValidator.get(() -> new PaymentOutboundValidator());
  }
}
