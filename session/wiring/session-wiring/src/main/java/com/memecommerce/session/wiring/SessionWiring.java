package com.memecommerce.session.wiring;

import com.memecomerce.session.infra.crypto.KmsSessionRefreshTokenCipher;
import com.memecomerce.session.infra.crypto.SessionRefreshTokenCipher;
import com.memecomerce.session.infra.export.SessionCommandOutboundPortImplV1;
import com.memecomerce.session.infra.export.SessionQueryOutboundPortImplV1;
import com.memecomerce.session.infra.repository.SessionRepositoryImplV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.ddb.SessionAuthorizationDdbClients;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.domain.validator.SessionValidator;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.kms.KmsClient;

public final class SessionWiring {
  private SessionWiring(){}

  private static final LazyWiring<SessionFactory> cachedFactory =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<SessionQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<SessionCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<SessionRepositoryV1> cachedRepo =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<SessionValidator> cachedValidator =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<SessionRefreshTokenCipher> cachedRefreshTokenCipher =
      new LazyWiring<>(SessionWiring.class);
  private static final LazyWiring<KmsClient> cachedKmsClient =
      new LazyWiring<>(SessionWiring.class);
  private static final String ENV_TABLE = System.getenv()
      .getOrDefault("ENV_TABLE", "memeowhub-session");
  private static final String ENV_KMS_KEY_ID = System.getenv("SESSION_KMS_KEY_ID");
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(SessionWiring.class);

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static KmsClient kmsClient() {
    return cachedKmsClient.get(
        () -> {
          try {
            String region = System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2");
            return KmsClient.builder()
                .region(Region.of(region))
                .httpClient(
                    UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofMillis(300))
                        .socketTimeout(Duration.ofSeconds(1))
                        .build())
                .overrideConfiguration(
                    ClientOverrideConfiguration.builder()
                        .apiCallAttemptTimeout(Duration.ofSeconds(1))
                        .apiCallTimeout(Duration.ofSeconds(2))
                        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
                        .build())
                .build();
          } catch (RuntimeException e) {
            throw new SessionCustomException(SessionExceptionCode.WIRING_CONFIGURATION_FAILED, e);
          }
        });
  }

  private static SessionRefreshTokenCipher refreshTokenCipher() {
    return cachedRefreshTokenCipher.get(
        () -> new KmsSessionRefreshTokenCipher(kmsClient(), ENV_KMS_KEY_ID));
  }

  private static SessionFactory sessionFactory() {
    return cachedFactory.get(() -> new SessionFactory());
  }

  private static SessionValidator sessionValidator() {
    return cachedValidator.get(() -> new SessionValidator());
  }

  public static SessionQueryOutboundPortV1 sessionQueryOutboundPort() {
    return cachedQueryOutboundPort.get(
        () -> new SessionQueryOutboundPortImplV1(sessionRepository(ddbClient())));
  }

  public static SessionQueryOutboundPortV1 sessionAuthorizerQueryOutboundPort() {
    return new SessionQueryOutboundPortImplV1(
        new SessionRepositoryImplV1(SessionAuthorizationDdbClients.ddbClient(), ENV_TABLE, sessionValidator(), null));
  }

  public static SessionQueryOutboundPortV1 sessionQueryOutboundPort(DynamoDbClient dynamoDbClient){
    return new SessionQueryOutboundPortImplV1(sessionRepository(dynamoDbClient));
  }

  public static SessionCommandOutboundPortV1 sessionCommandOutboundPort() {
    return cachedCommandOutboundPort.get(
        () ->
            new SessionCommandOutboundPortImplV1(
                clock(), sessionFactory(), sessionRepository(ddbClient())));
  }

  public static SessionCommandOutboundPortV1 sessionCommandOutboundPort(DynamoDbClient dynamoDbClient){
    return new SessionCommandOutboundPortImplV1(clock(), sessionFactory(), sessionRepository(dynamoDbClient));
  }

  private static SessionRepositoryV1 sessionRepository(DynamoDbClient dynamoDbClient) {
    return cachedRepo.get(
        () ->
            new SessionRepositoryImplV1(
                dynamoDbClient, ENV_TABLE, sessionValidator(), refreshTokenCipher()));
  }
}
