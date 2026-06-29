package com.memecommerce.user.wiring.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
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
import com.memecommerce.user.app.auth.AuthApplicationServiceImplV1;
import com.memecommerce.user.app.auth.PostAuthenticationApplicationServiceImplV1;
import com.memecommerce.user.app.auth.PostConfirmationApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.port.cognito.client.CognitoTokenClient;
import com.memecommerce.user.auth.infra.client.CognitoTokenClientImplV1;
import com.memecommerce.user.auth.infra.env.EnvProvider;
import com.memecommerce.user.auth.infra.env.EnvVars;
import com.memecommerce.user.auth.infra.env.EnvVarsLoader;
import com.memecommerce.user.auth.infra.env.SystemEnvProvider;
import com.memecommerce.user.auth.infra.identity.IdentityParserImpl;
import com.memecommerce.user.auth.infra.service.AuthServiceImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.auth.contract.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.auth.service.AuthServiceV1;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.auth.identity.IdentityParser;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.net.http.HttpClient;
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

public final class AuthWiring {

  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");

  private static volatile ObjectMapper om;
  private static volatile HttpClient httpClient;
  private static volatile SdkHttpClient cachedAwsHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserFactory cachedUserFactory;
  private static volatile UserValidator cachedUserValidator;
  private static volatile UserQueryRepositoryV1 cachedUserQueryRepository;
  private static volatile UserAtomicRepositoryV1 cachedUserAtomicRepository;
  private static volatile UserServiceV1 cachedService;
  private static volatile AuthServiceV1 cachedAuthService;
  private static volatile AuthApplicationServiceV1 cachedAuthApplicationService;
  private static volatile PostConfirmationApplicationServiceV1 cachedPostConfirmationApplicationService;
  private static volatile PostAuthenticationApplicationServiceV1 cachedPostAuthenticationApplicationService;
  private static volatile SessionFactory cachedSessionFactory;
  private static volatile SessionValidator cachedSessionValidator;
  private static volatile SessionRepositoryV1 cachedSessionRepository;
  private static volatile SessionRefreshTokenCipher cachedRefreshTokenCipher;
  private static volatile KmsClient cachedKmsClient;
  private static volatile SessionQueryOutboundPortV1 cachedSessionQueryOutboundPort;
  private static volatile SessionCommandOutboundPortV1 cachedSessionCommandOutboundPort;

  private AuthWiring() {}

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(region())
                .httpClient(awsHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = om;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (om == null) {
        om = JsonMapperFactory.defaultMapper();
      }
      return om;
    }
  }

  private static HttpClient httpClient() {
    HttpClient local = httpClient;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (httpClient == null) {
        httpClient =
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
      }
      return httpClient;
    }
  }

  private static PubIdGenerator pubIdGenerator() {
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  private static UserFactory userFactory() {
    UserFactory local = cachedUserFactory;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserFactory == null) {
        cachedUserFactory = new UserFactory(pubIdGenerator());
      }
      return cachedUserFactory;
    }
  }

  private static UserValidator userValidator() {
    UserValidator local = cachedUserValidator;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserValidator == null) {
        cachedUserValidator = new UserValidator();
      }
      return cachedUserValidator;
    }
  }

  private static UserQueryRepositoryV1 userQueryRepository() {
    UserQueryRepositoryV1 local = cachedUserQueryRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserQueryRepository == null) {
        cachedUserQueryRepository =
            new UserQueryRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator());
      }
      return cachedUserQueryRepository;
    }
  }

  private static UserAtomicRepositoryV1 userAtomicRepository() {
    UserAtomicRepositoryV1 local = cachedUserAtomicRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserAtomicRepository == null) {
        cachedUserAtomicRepository =
            new UserAtomicRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator());
      }
      return cachedUserAtomicRepository;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedService == null) {
        cachedService =
            new UserServiceImplV1(
                clock(), userFactory(), userQueryRepository(), userAtomicRepository());
      }
      return cachedService;
    }
  }

  public static AuthServiceV1 authService() {
    AuthServiceV1 local = cachedAuthService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedAuthService == null) {
        EnvProvider env = new SystemEnvProvider();
        EnvVars envVars = new EnvVarsLoader().load(env);
        CognitoTokenClient tokenClient = new CognitoTokenClientImplV1(objectMapper(), httpClient());
        cachedAuthService = new AuthServiceImplV1(env, envVars, tokenClient);
      }
      return cachedAuthService;
    }
  }

  public static AuthApplicationServiceV1 applicationService(
      SessionQueryOutboundPortV1 sessionOutboundPort,
      SessionCommandOutboundPortV1 sessionCommandOutboundPort) {

    AuthApplicationServiceV1 local = cachedAuthApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedAuthApplicationService == null) {
        IdentityParser parser = new IdentityParserImpl();
        cachedAuthApplicationService =
            new AuthApplicationServiceImplV1(
                authService(), userService(), parser, sessionOutboundPort, sessionCommandOutboundPort);
      }
      return cachedAuthApplicationService;
    }
  }

  public static AuthApplicationServiceV1 applicationService() {
    return applicationService(sessionQueryOutboundPort(), sessionCommandOutboundPort());
  }

  private static SessionQueryOutboundPortV1 sessionQueryOutboundPort() {
    SessionQueryOutboundPortV1 local = cachedSessionQueryOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedSessionQueryOutboundPort == null) {
        cachedSessionQueryOutboundPort =
            new SessionQueryOutboundPortImplV1(sessionRepository());
      }
      return cachedSessionQueryOutboundPort;
    }
  }

  private static SessionCommandOutboundPortV1 sessionCommandOutboundPort() {
    SessionCommandOutboundPortV1 local = cachedSessionCommandOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedSessionCommandOutboundPort == null) {
        cachedSessionCommandOutboundPort =
            new SessionCommandOutboundPortImplV1(
                clock(), sessionFactory(), sessionRepository());
      }
      return cachedSessionCommandOutboundPort;
    }
  }

  private static SessionRepositoryV1 sessionRepository() {
    SessionRepositoryV1 local = cachedSessionRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedSessionRepository == null) {
        cachedSessionRepository =
            new SessionRepositoryImplV1(
                ddbClient(), sessionTableName(), sessionValidator(), refreshTokenCipher());
      }
      return cachedSessionRepository;
    }
  }

  private static SessionFactory sessionFactory() {
    SessionFactory local = cachedSessionFactory;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedSessionFactory == null) {
        cachedSessionFactory = new SessionFactory();
      }
      return cachedSessionFactory;
    }
  }

  private static SessionValidator sessionValidator() {
    SessionValidator local = cachedSessionValidator;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedSessionValidator == null) {
        cachedSessionValidator = new SessionValidator();
      }
      return cachedSessionValidator;
    }
  }

  private static SessionRefreshTokenCipher refreshTokenCipher() {
    SessionRefreshTokenCipher local = cachedRefreshTokenCipher;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedRefreshTokenCipher == null) {
        cachedRefreshTokenCipher =
            new KmsSessionRefreshTokenCipher(kmsClient(), System.getenv("SESSION_KMS_KEY_ID"));
      }
      return cachedRefreshTokenCipher;
    }
  }

  private static KmsClient kmsClient() {
    KmsClient local = cachedKmsClient;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedKmsClient == null) {
        try {
          cachedKmsClient =
              KmsClient.builder()
                  .region(region())
                  .httpClient(awsHttpClient())
                  .overrideConfiguration(kmsOverrides())
                  .build();
        } catch (RuntimeException e) {
          throw new SessionCustomException(
              SessionExceptionCode.WIRING_CONFIGURATION_FAILED, e);
        }
      }
      return cachedKmsClient;
    }
  }

  private static String sessionTableName() {
    return Optional.ofNullable(System.getenv("ENV_TABLE")).orElse("memeowhub-session");
  }

  private static SdkHttpClient awsHttpClient() {
    SdkHttpClient local = cachedAwsHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedAwsHttpClient == null) {
        cachedAwsHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(400))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedAwsHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static ClientOverrideConfiguration kmsOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofSeconds(3))
        .apiCallTimeout(Duration.ofSeconds(10))
        .retryPolicy(RetryPolicy.defaultRetryPolicy())
        .build();
  }

  private static Region region() {
    return Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));
  }

  public static PostConfirmationApplicationServiceV1 postConfirmationApplicationService() {
    PostConfirmationApplicationServiceV1 local = cachedPostConfirmationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedPostConfirmationApplicationService == null) {
        cachedPostConfirmationApplicationService =
            new PostConfirmationApplicationServiceImplV1(userService(), new IdentityParserImpl());
      }
      return cachedPostConfirmationApplicationService;
    }
  }

  public static PostAuthenticationApplicationServiceV1 postAuthenticationApplicationService() {
    PostAuthenticationApplicationServiceV1 local = cachedPostAuthenticationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedPostAuthenticationApplicationService == null) {
        cachedPostAuthenticationApplicationService =
            new PostAuthenticationApplicationServiceImplV1(userService());
      }
      return cachedPostAuthenticationApplicationService;
    }
  }
}
