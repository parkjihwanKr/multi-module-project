package com.memecommerce.user.wiring.auth;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.wiring.SessionWiring;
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

  private AuthWiring() {}

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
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

  private static UserServiceV1 userService() {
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

  private static AuthServiceV1 authService() {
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

  private static AuthApplicationServiceV1 applicationService(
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
    return applicationService(
        SessionWiring.sessionQueryOutboundPort(),
        SessionWiring.sessionCommandOutboundPort());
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
