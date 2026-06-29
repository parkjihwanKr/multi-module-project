package com.memecommerce.user.wiring.cognito;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.app.cognito.PostAuthenticationTriggerApplicationServiceImplV1;
import com.memecommerce.user.app.cognito.PostConfirmationTriggerApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.auth.identity.IdentityParser;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Duration;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CognitoTriggerWiring {

  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserFactory cachedUserFactory;
  private static volatile UserValidator cachedUserValidator;
  private static volatile UserQueryRepositoryV1 cachedUserQueryRepository;
  private static volatile UserAtomicRepositoryV1 cachedUserAtomicRepository;
  private static volatile UserServiceV1 cachedUserService;
  private static volatile IdentityParser cachedIdentityParser;
  private static volatile PostConfirmationApplicationServiceV1 cachedPostConfirmationApplicationService;
  private static volatile PostAuthenticationApplicationServiceV1 cachedPostAuthenticationApplicationService;

  private CognitoTriggerWiring() {}

  public static PostConfirmationApplicationServiceV1 postConfirmationApplicationService() {
    PostConfirmationApplicationServiceV1 local = cachedPostConfirmationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedPostConfirmationApplicationService == null) {
        cachedPostConfirmationApplicationService =
            new PostConfirmationTriggerApplicationServiceImplV1(userService(), identityParser());
      }
      return cachedPostConfirmationApplicationService;
    }
  }

  public static PostAuthenticationApplicationServiceV1 postAuthenticationApplicationService() {
    PostAuthenticationApplicationServiceV1 local = cachedPostAuthenticationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedPostAuthenticationApplicationService == null) {
        cachedPostAuthenticationApplicationService =
            new PostAuthenticationTriggerApplicationServiceImplV1(userService());
      }
      return cachedPostAuthenticationApplicationService;
    }
  }

  private static UserServiceV1 userService() {
    UserServiceV1 local = cachedUserService;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedUserService == null) {
        cachedUserService =
            new UserServiceImplV1(
                UTC_CLOCK, userFactory(), userQueryRepository(), userAtomicRepository());
      }
      return cachedUserService;
    }
  }

  private static UserQueryRepositoryV1 userQueryRepository() {
    UserQueryRepositoryV1 local = cachedUserQueryRepository;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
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

    synchronized (CognitoTriggerWiring.class) {
      if (cachedUserAtomicRepository == null) {
        cachedUserAtomicRepository =
            new UserAtomicRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator());
      }
      return cachedUserAtomicRepository;
    }
  }

  private static UserFactory userFactory() {
    UserFactory local = cachedUserFactory;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedUserFactory == null) {
        cachedUserFactory = new UserFactory(pubIdGenerator());
      }
      return cachedUserFactory;
    }
  }

  private static PubIdGenerator pubIdGenerator() {
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  private static UserValidator userValidator() {
    UserValidator local = cachedUserValidator;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedUserValidator == null) {
        cachedUserValidator = new UserValidator();
      }
      return cachedUserValidator;
    }
  }

  private static IdentityParser identityParser() {
    IdentityParser local = cachedIdentityParser;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedIdentityParser == null) {
        cachedIdentityParser = new CognitoTriggerIdentityParser(objectMapper());
      }
      return cachedIdentityParser;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CognitoTriggerWiring.class) {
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

    synchronized (CognitoTriggerWiring.class) {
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

  private static final class CognitoTriggerIdentityParser implements IdentityParser {

    private final ObjectMapper objectMapper;

    private CognitoTriggerIdentityParser(ObjectMapper objectMapper) {
      this.objectMapper = objectMapper;
    }

    @Override
    public String extractProviderNameOrNull(String identitiesJson) {
      JsonNode root = readTreeOrNull(identitiesJson);
      if (root == null || !root.isArray() || root.isEmpty()) {
        return null;
      }

      for (JsonNode node : root) {
        if (isTrue(node.get("primary"))) {
          String providerName = textOrNull(node.get("providerName"));
          if (providerName != null) {
            return providerName;
          }
        }
      }

      return textOrNull(root.get(0).get("providerName"));
    }

    @Override
    public String extractSub(String idToken) {
      throw new UnsupportedOperationException(
          "CognitoTriggerIdentityParser only supports Cognito trigger identities.");
    }

    @Override
    public String extractSubFromAccessToken(String accessToken) {
      throw new UnsupportedOperationException(
          "CognitoTriggerIdentityParser only supports Cognito trigger identities.");
    }

    private JsonNode readTreeOrNull(String json) {
      if (json == null || json.isBlank()) {
        return null;
      }
      try {
        return objectMapper.readTree(json);
      } catch (Exception e) {
        return null;
      }
    }

    private static String textOrNull(JsonNode node) {
      if (node == null || node.isNull()) {
        return null;
      }
      String value = node.asText(null);
      if (value == null) {
        return null;
      }
      value = value.trim();
      return value.isEmpty() ? null : value;
    }

    private static boolean isTrue(JsonNode node) {
      if (node == null || node.isNull()) {
        return false;
      }
      if (node.isBoolean()) {
        return node.booleanValue();
      }
      return node.isTextual() && "true".equalsIgnoreCase(node.textValue());
    }
  }
}
