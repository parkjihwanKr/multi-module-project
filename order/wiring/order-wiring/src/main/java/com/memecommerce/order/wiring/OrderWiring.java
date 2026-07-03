package com.memecommerce.order.wiring;

import com.memecommerce.order.app.DeleteOrderApplicationServiceImplV1;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.contract.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.infra.export.OrderQueryOutboundPortImplV1;
import com.memecommerce.order.infra.repository.OrderAtomicRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderQueryRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderWiring {
  private OrderWiring() {}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile OrderQueryRepositoryV1 cachedCrudRepo;
  private static volatile OrderAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile OrderTxnRepositoryV2 cachedTxnRepo;
  private static volatile OrderValidator cachedValidator;
  private static volatile OrderCommandServiceV1 cachedCommandService;
  private static volatile DeleteOrderApplicationServiceV1 cachedDeleteRestoreApplicationService;
  private static volatile OrderQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static OrderTxnRepositoryV2 orderTxnRepository() {
    OrderTxnRepositoryV2 local = cachedTxnRepo;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedTxnRepo == null) {
        cachedTxnRepo =
            new OrderTxnRepositoryImplV2(ddbClient(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator());
      }
      return cachedTxnRepo;
    }
  }

  private static OrderValidator validator() {
    OrderValidator local = cachedValidator;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new OrderValidator();
      }
      return cachedValidator;
    }
  }

  private static OrderQueryRepositoryV1 orderCrudRepository() {
    OrderQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new OrderQueryRepositoryImplV1(ddbClient(), ORDERS_TABLE, validator());
      }
      return cachedCrudRepo;
    }
  }

  private static OrderAtomicRepositoryV1 orderAtomicRepository() {
    OrderAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo = new OrderAtomicRepositoryImplV1(ORDERS_TABLE, ddbClient(), validator());
      }
      return cachedAtomicRepo;
    }
  }

  private static OrderCommandServiceV1 commandService() {
    OrderCommandServiceV1 local = cachedCommandService;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService =
            new OrderCommandServiceImplV1(
                clock(), orderAtomicRepository(), orderTxnRepository());
      }
      return cachedCommandService;
    }
  }

  public static DeleteOrderApplicationServiceV1 deleteRestoreApplicationService() {
    DeleteOrderApplicationServiceV1 local = cachedDeleteRestoreApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedDeleteRestoreApplicationService == null) {
        cachedDeleteRestoreApplicationService =
            new DeleteOrderApplicationServiceImplV1(
                UserExportWiring.useOutboundPort(),
                QueryOrderWiring.service(),
                new DeleteRestoreOrderPolicyImplV1(),
                commandService());
      }
      return cachedDeleteRestoreApplicationService;
    }
  }

  public static OrderQueryOutboundPortV1 outboundPort() {
    OrderQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new OrderQueryOutboundPortImplV1(orderCrudRepository());
      }
      return cachedQueryOutboundPort;
    }
  }
}
