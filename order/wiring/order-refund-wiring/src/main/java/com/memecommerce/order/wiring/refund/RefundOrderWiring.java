package com.memecommerce.order.wiring.refund;

import com.memecommerce.order.app.refund.RefundOrderApplicationServiceImplV1;
import com.memecommerce.order.app.refund.policy.RefundOrderPolicyImplV1;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.infra.refund.repository.RefundOrderTxnDdbAdapterV1;
import com.memecommerce.order.infra.refund.service.RefundOrderServiceImplV1;
import com.memecommerce.order.infra.refund.validator.RefundOrderValidator;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class RefundOrderWiring {
  private RefundOrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<RefundOrderApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(RefundOrderApplicationServiceV1.class);
  private static final LazyWiring<RefundOrderServiceV1> cachedService =
      new LazyWiring<>(RefundOrderApplicationServiceV1.class);
  private static final LazyWiring<RefundOrderTxnDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(RefundOrderApplicationServiceV1.class);
  private static final LazyWiring<RefundOrderValidator> cachedValidator =
      new LazyWiring<>(RefundOrderApplicationServiceV1.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static RefundOrderApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddb();
          return new RefundOrderApplicationServiceImplV1(
              new RefundOrderPolicyImplV1(),
              QueryOrderWiring.service(dynamoDbClient),
              service(dynamoDbClient));
        });
  }

  public static RefundOrderServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new RefundOrderServiceImplV1(clock(), repository(dynamoDbClient)));
  }

  private static DynamoDbClient ddb() {
    return AwsDdbClients.ddbClient();
  }

  private static RefundOrderTxnDdbAdapterV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new RefundOrderTxnDdbAdapterV1(
                dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator()));
  }

  private static RefundOrderValidator validator() {
    return cachedValidator.get(() -> new RefundOrderValidator());
  }
}
