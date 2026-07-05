package com.memecommerce.cart.wiring;

import com.memecommerce.cart.app.CartApplicationServiceImplV1;
import com.memecommerce.cart.app.policy.CartPolicies;
import com.memecommerce.cart.app.policy.create.CreateCartPolicy;
import com.memecommerce.cart.app.policy.create.CreateCartPolicyImplV1;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicy;
import com.memecommerce.cart.app.policy.delete.HardDeleteCartPolicyImplV1;
import com.memecommerce.cart.app.policy.patch.PatchCartItemQuantityPolicy;
import com.memecommerce.cart.app.policy.patch.PatchCartItemQuantityPolicyImplV1;
import com.memecommerce.cart.domain.factory.CartFactory;
import com.memecommerce.cart.infra.repository.CartAtomicRepositoryImplV1;
import com.memecommerce.cart.infra.repository.CartQueryRepositoryImplV1;
import com.memecommerce.cart.infra.repository.CartTxnRepositoryImplV1;
import com.memecommerce.cart.infra.service.CartCommandServiceImplV1;
import com.memecommerce.cart.infra.service.CartQueryServiceImplV1;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import com.memecommerce.cart.port.repository.CartTxnRepositoryV1;
import com.memecommerce.cart.port.service.CartCommandServiceV1;
import com.memecommerce.cart.port.service.CartQueryServiceV1;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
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

public class CartWiring {
  private CartWiring(){}
  private static final String CARTS_TABLE =
      Optional.ofNullable(System.getenv("CARTS_TABLE"))
          .orElse("memeowhub-carts");

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CartFactory cachedFactory;
  private static volatile CartValidator cachedValidator;
  private static volatile CreateCartPolicy cachedCreatePolicy;
  private static volatile PatchCartItemQuantityPolicy cachedPatchPolicy;
  private static volatile HardDeleteCartPolicy cachedHardDeletePolicy;
  private static volatile CartPolicies cachedPolicies;
  private static volatile CartApplicationServiceV1 cachedCartApplicationService;
  private static volatile CartQueryServiceV1 cachedQueryService;
  private static volatile CartCommandServiceV1 cachedCommandService;
  private static volatile CartQueryRepositoryImplV1 cachedQueryRepository;
  private static volatile CartAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile CartTxnRepositoryV1 cachedTxnRepository;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CartFactory factory() {
    CartFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new CartFactory();
      }
      return cachedFactory;
    }
  }

  public static CartValidator validator() {
    CartValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new CartValidator();
      }
      return cachedValidator;
    }
  }

  private static CreateCartPolicy createPolicy() {
    CreateCartPolicy local = cachedCreatePolicy;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedCreatePolicy == null) {
        cachedCreatePolicy = new CreateCartPolicyImplV1();
      }
      return cachedCreatePolicy;
    }
  }

  private static PatchCartItemQuantityPolicy patchPolicy() {
    PatchCartItemQuantityPolicy local = cachedPatchPolicy;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedPatchPolicy == null) {
        cachedPatchPolicy = new PatchCartItemQuantityPolicyImplV1();
      }
      return cachedPatchPolicy;
    }
  }

  private static HardDeleteCartPolicy hardDeletePolicy() {
    HardDeleteCartPolicy local = cachedHardDeletePolicy;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedHardDeletePolicy == null) {
        cachedHardDeletePolicy = new HardDeleteCartPolicyImplV1();
      }
      return cachedHardDeletePolicy;
    }
  }

  public static CartPolicies policies() {
    CartPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedPolicies == null) {
        cachedPolicies = new CartPolicies(
            createPolicy(), patchPolicy(), hardDeletePolicy());
      }
      return cachedPolicies;
    }
  }

  public static CartQueryServiceV1 queryService(){
    CartQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedQueryService != null)
        return cachedQueryService;
      cachedQueryService = new CartQueryServiceImplV1(
          queryRepository());
      return cachedQueryService;
    }
  }

  private static CartQueryRepositoryImplV1 queryRepository() {
    CartQueryRepositoryImplV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new CartQueryRepositoryImplV1(
            ddbClient(),
            CARTS_TABLE,
            validator());
      }
      return cachedQueryRepository;
    }
  }

  public static CartCommandServiceV1 commandService(){
    CartCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new CartCommandServiceImplV1(
            clock(),
            factory(),
            atomicRepository(),
            txnRepository());
      }
      return cachedCommandService;
    }
  }

  public static CartTxnRepositoryV1 txnRepository() {
    CartTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository = new CartTxnRepositoryImplV1(
            ddbClient(),
            CARTS_TABLE,
            validator());
      }
      return cachedTxnRepository;
    }
  }

  public static CartAtomicRepositoryV1 atomicRepository() {
    CartAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository = new CartAtomicRepositoryImplV1(
            ddbClient(),
            CARTS_TABLE,
            validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static CartApplicationServiceV1 applicationService() {
    CartApplicationServiceV1 local = cachedCartApplicationService;
    if (local != null) return local;

    synchronized (CartWiring.class) {
      if (cachedCartApplicationService != null)
        return cachedCartApplicationService;
      cachedCartApplicationService = new CartApplicationServiceImplV1(
          policies(),
          queryService(),
          commandService(),
          UserExportWiring.useOutboundPort(ddbClient()),
          ProductExportWiring.queryOutboundPort(ddbClient()),
          EmojiExportWiring.queryOutboundPort(ddbClient()),
          MemeEmojiExportWiring.outboundPort(ddbClient()));
      return cachedCartApplicationService;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CartWiring.class) {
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

    synchronized (CartWiring.class) {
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
}
