package com.memecommerce.session.wiring;

import com.memecomerce.session.infra.crypto.KmsSessionRefreshTokenCipher;
import com.memecomerce.session.infra.crypto.SessionRefreshTokenCipher;
import com.memecomerce.session.infra.export.SessionCommandOutboundPortImplV1;
import com.memecomerce.session.infra.export.SessionQueryOutboundPortImplV1;
import com.memecomerce.session.infra.repository.SessionRepositoryImplV1;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.domain.validator.SessionValidator;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.kms.KmsClient;

public final class SessionWiring {
  private SessionWiring(){}
  private static volatile SessionFactory cachedFactory;
  private static volatile SessionQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile SessionCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile SessionRepositoryV1 cachedRepo;
  private static volatile SessionValidator cachedValidator;
  private static volatile SessionRefreshTokenCipher cachedRefreshTokenCipher;
  private static volatile KmsClient cachedKmsClient;
  private static final String ENV_TABLE = System.getenv()
      .getOrDefault("ENV_TABLE", "memeowhub-session");
  private static final String ENV_KMS_KEY_ID = System.getenv("SESSION_KMS_KEY_ID");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (SessionWiring.class) {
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

    synchronized (SessionWiring.class) {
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
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static KmsClient kmsClient() {
    KmsClient local = cachedKmsClient;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedKmsClient == null) {
        try {
          String region = System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2");
          cachedKmsClient = KmsClient.builder().region(Region.of(region)).build();
        } catch (RuntimeException e) {
          throw new SessionCustomException(
              SessionExceptionCode.WIRING_CONFIGURATION_FAILED, e);
        }
      }
      return cachedKmsClient;
    }
  }

  private static SessionRefreshTokenCipher refreshTokenCipher() {
    SessionRefreshTokenCipher local = cachedRefreshTokenCipher;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedRefreshTokenCipher == null) {
        cachedRefreshTokenCipher =
            new KmsSessionRefreshTokenCipher(kmsClient(), ENV_KMS_KEY_ID);
      }
      return cachedRefreshTokenCipher;
    }
  }

  private static SessionFactory sessionFactory(){
    SessionFactory local = cachedFactory;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedFactory == null) cachedFactory = new SessionFactory();
      return cachedFactory;
    }
  }

  private static SessionValidator sessionValidator(){
    SessionValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedValidator == null) cachedValidator = new SessionValidator();
      return cachedValidator;
    }
  }

  public static SessionQueryOutboundPortV1 sessionQueryOutboundPort(){
    SessionQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedQueryOutboundPort == null)
        cachedQueryOutboundPort = new SessionQueryOutboundPortImplV1(sessionRepository());
      return cachedQueryOutboundPort;
    }
  }

  public static SessionCommandOutboundPortV1 sessionCommandOutboundPort(){
    SessionCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedCommandOutboundPort == null)
        cachedCommandOutboundPort
            = new SessionCommandOutboundPortImplV1(clock(), sessionFactory(), sessionRepository());
      return cachedCommandOutboundPort;
    }
  }

  private static SessionRepositoryV1 sessionRepository(){
    SessionRepositoryV1 local = cachedRepo;
    if (local != null) return local;
    synchronized (SessionWiring.class) {
      if (cachedRepo == null)
        cachedRepo =
            new SessionRepositoryImplV1(
                ddbClient(), ENV_TABLE, sessionValidator(), refreshTokenCipher());
      return cachedRepo;
    }
  }
}
