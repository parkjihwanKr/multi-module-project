package com.memecommerce.user.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.time.PlatformClocks;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.user.app.AuthApplicationServiceImplV1;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.infra.cognito.CognitoTokenClient;
import com.memecommerce.user.infra.env.EnvProvider;
import com.memecommerce.user.infra.env.EnvVars;
import com.memecommerce.user.infra.env.EnvVarsLoader;
import com.memecommerce.user.infra.env.SystemEnvProvider;
import com.memecommerce.user.infra.export.UserQueryOutboundPortImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.identity.IdentityParserImpl;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.AuthServiceImplV1;
import com.memecommerce.user.infra.service.CognitoTokenClientImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserAttributeValidator;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.AuthServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class UserWiring {
  private UserWiring(){}
  private static volatile UserFactory cachedFactory;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserValidator cachedValidator;
  private static volatile UserAttributeValidator cachedAttributeValidator;
  private static volatile UserServiceV1 cachedService;
  private static volatile AuthServiceV1 cachedAuthService;
  private static volatile UserQueryRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static volatile AuthApplicationServiceV1 cachedAuthApplicationService;
  private static volatile UserQueryOutboundPortV1 cachedPort;
  private static volatile ObjectMapper om;
  private static volatile HttpClient httpClient;
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memecommerce-users");

  private static DynamoDbClient ddbClient() {
    return AwsClients.DDB;
  }
  private static DynamoDbEnhancedClient enhancedClient() {
    return AwsClients.ENH;
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = om;
    if (local != null) return local;
    synchronized (UserWiring.class) {
      if (om == null) om = JsonMapperFactory.defaultMapper();
      return om;
    }
  }

  private static HttpClient httpClient(){
    HttpClient local = httpClient;
    if (local != null) return local;
    synchronized (UserWiring.class) {
      if (httpClient == null) {
        httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
      }
      return httpClient;
    }
  }

  private static Clock clock() {
    return PlatformClocks.utc();
  }

  public static PubIdGenerator pubIdGenerator(){
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  public static UserFactory factory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(pubIdGenerator());
      }
      return cachedFactory;
    }
  }

  public static UserValidator validator() {
    UserValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserValidator();
      }
      return cachedValidator;
    }
  }

  public static UserAttributeValidator attributeValidator() {
    UserAttributeValidator local = cachedAttributeValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAttributeValidator == null) {
        cachedAttributeValidator = new UserAttributeValidator();
      }
      return cachedAttributeValidator;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(
            clock(), factory(), queryRepo(), atomicRepo());
      }
      return cachedService;
    }
  }

  public static AuthServiceV1 authService() {
    AuthServiceV1 local = cachedAuthService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAuthService == null) {
        EnvProvider env = new SystemEnvProvider();
        EnvVars envVars = new EnvVarsLoader().load(env);
        CognitoTokenClient tokenClient = new CognitoTokenClientImplV1(objectMapper(), httpClient());
        cachedAuthService = new AuthServiceImplV1(env, envVars, tokenClient);
      }
      return cachedAuthService;
    }
  }

  public static UserQueryRepositoryV1 queryRepo() {
    UserQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new UserQueryRepositoryImplV1(
            ddbClient(), ENV_TABLE, objectMapper(), validator(), attributeValidator());
      }
      return cachedCrudRepo;
    }
  }

  public static UserAtomicRepositoryV1 atomicRepo() {
    UserAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo = new UserAtomicRepositoryImplV1(ddbClient(), ENV_TABLE);
      }
      return cachedAtomicRepo;
    }
  }

  public static UserApplicationServiceV1 userApplicationService(
      FileOutboundPortV1 fileOutboundPort) {
    UserApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService
            = new UserApplicationServiceImplV1(userService(), fileOutboundPort);
      }
      return cachedApplicationService;
    }
  }

  public static AuthApplicationServiceV1 authApplicationService(
      SessionQueryOutboundPortV1 sessionOutboundPort,
      SessionCommandOutboundPortV1 sessionCommandOutboundPort) {

    AuthApplicationServiceV1 local = cachedAuthApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAuthApplicationService == null) {
        IdentityParser parser = new IdentityParserImpl(); // Jsons 주입 제거
        cachedAuthApplicationService =
            new AuthApplicationServiceImplV1(
                authService(), userService(), parser, sessionOutboundPort, sessionCommandOutboundPort);
      }
      return cachedAuthApplicationService;
    }
  }

  public static UserQueryOutboundPortV1 useOutboundPort(){
    UserQueryOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserQueryOutboundPortImplV1(queryRepo());
      }
      return cachedPort;
    }
  }
}
