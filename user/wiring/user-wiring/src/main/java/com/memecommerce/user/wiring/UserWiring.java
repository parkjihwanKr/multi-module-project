package com.memecommerce.user.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.session.port.export.SessionOutboundPortV1;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.user.app.AuthApplicationServiceImplV1;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.infra.cognito.CognitoTokenClient;
import com.memecommerce.user.infra.env.EnvProvider;
import com.memecommerce.user.infra.env.EnvVars;
import com.memecommerce.user.infra.env.EnvVarsLoader;
import com.memecommerce.user.infra.env.SystemEnvProvider;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserCrudRepositoryImplV1;
import com.memecommerce.user.infra.service.AuthServiceImplV1;
import com.memecommerce.user.infra.service.CognitoTokenClientImplV1;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.infra.identity.IdentityParserImpl;
import com.memecommerce.user.infra.export.UserOutboundPortImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.repository.UserRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserCrudRepositoryV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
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
  private static volatile UserServiceV1 cachedService;
  private static volatile AuthServiceV1 cachedAuthService;
  private static volatile UserCrudRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static volatile AuthApplicationServiceV1 cachedAuthApplicationService;
  private static volatile UserOutboundPortV1 cachedPort;
  private static volatile Clock cachedClock;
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
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (UserWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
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

  public static UserFactory userFactory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(pubIdGenerator());
      }
      return cachedFactory;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(
            clock(), userFactory(), userCrudRepo(), userAtomicRepo());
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

  public static UserCrudRepositoryV1 userCrudRepo() {
    UserCrudRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new UserCrudRepositoryImplV1(enhancedClient(), ENV_TABLE);
      }
      return cachedCrudRepo;
    }
  }

  public static UserAtomicRepositoryV1 userAtomicRepo() {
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
      SessionQueryOutboundPortV1 sessionOutboundPort) {

    AuthApplicationServiceV1 local = cachedAuthApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAuthApplicationService == null) {
        IdentityParser parser = new IdentityParserImpl(); // Jsons 주입 제거
        cachedAuthApplicationService =
            new AuthApplicationServiceImplV1(
                authService(), userService(), parser, sessionOutboundPort);
      }
      return cachedAuthApplicationService;
    }
  }

  public static UserOutboundPortV1 useOutboundPort(){
    UserOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserOutboundPortImplV1(userCrudRepo());
      }
      return cachedPort;
    }
  }
}
