package com.memecommerce.cart.wiring;

import com.memecommerce.cart.app.CartApplicationServiceImplV1;
import com.memecommerce.cart.app.policy.CartPolicies;
import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.create.CreateCartPolicyImplV1;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicy;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicyImplV1;
import com.memecommerce.cart.domain.factory.CartFactory;
import com.memecommerce.cart.infra.repository.CartQueryRepositoryImplV1;
import com.memecommerce.cart.infra.repository.CartTxnRepositoryImplV1;
import com.memecommerce.cart.infra.service.CartCommandServiceImplV1;
import com.memecommerce.cart.infra.service.CartQueryServiceImplV1;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.repository.CartTxnRepositoryV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CartWiring {
  private CartWiring(){}
  private static final String CARTS_TABLE =
      Optional.ofNullable(System.getenv("CARTS_TABLE"))
          .orElse("memeowhub-carts");
  private static final LazyWiring<CartFactory> cachedFactory = new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartValidator> cachedValidator =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CreateCartPolicy> cachedCreatePolicy =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<HardDeleteCartPolicy> cachedHardDeletePolicy =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartPolicies> cachedPolicies = new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartApplicationServiceV1> cachedCartApplicationService =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartQueryServiceV1> cachedQueryService =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartCommandServiceV1> cachedCommandService =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartQueryRepositoryImplV1> cachedQueryRepository =
      new LazyWiring<>(CartWiring.class);
  private static final LazyWiring<CartTxnRepositoryV1> cachedTxnRepository =
      new LazyWiring<>(CartWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static CartFactory factory() {
    return cachedFactory.get(() -> new CartFactory());
  }

  private static CartValidator validator() {
    return cachedValidator.get(() -> new CartValidator());
  }

  private static CreateCartPolicy createPolicy() {
    return cachedCreatePolicy.get(() -> new CreateCartPolicyImplV1());
  }

  private static HardDeleteCartPolicy hardDeletePolicy() {
    return cachedHardDeletePolicy.get(() -> new HardDeleteCartPolicyImplV1());
  }

  private static CartPolicies policies() {
    return cachedPolicies.get(() -> new CartPolicies(createPolicy(), hardDeletePolicy()));
  }

  private static CartQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    return cachedQueryService.get(
        () -> new CartQueryServiceImplV1(queryRepository(dynamoDbClient)));
  }

  private static CartQueryRepositoryImplV1 queryRepository(DynamoDbClient dynamoDbClient) {
    return cachedQueryRepository.get(
        () -> new CartQueryRepositoryImplV1(dynamoDbClient, CARTS_TABLE, validator()));
  }

  private static CartCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    return cachedCommandService.get(
        () -> new CartCommandServiceImplV1(clock(), factory(), txnRepository(dynamoDbClient)));
  }

  private static CartTxnRepositoryV1 txnRepository(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepository.get(
        () -> new CartTxnRepositoryImplV1(dynamoDbClient, CARTS_TABLE, validator()));
  }

  public static CartApplicationServiceV1 applicationService() {
    return cachedCartApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CartApplicationServiceImplV1(
              policies(),
              queryService(dynamoDbClient),
              commandService(dynamoDbClient),
              CommerceCatalogExportWiring.outboundPort(dynamoDbClient));
        });
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
