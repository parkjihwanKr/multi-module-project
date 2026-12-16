package com.memecommerce.user.wiring.cognito;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.app.cognito.PostAuthenticationTriggerApplicationServiceImplV1;
import com.memecommerce.user.app.cognito.PostConfirmationTriggerApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.infra.ddb.factory.UserFactory;
import com.memecommerce.user.infra.cognito.client.CognitoIdentityProviderClients;
import com.memecommerce.user.infra.cognito.identity.CognitoTriggerIdentityParser;
import com.memecommerce.user.infra.cognito.service.CognitoUserAttributeCommandPortImplV1;
import com.memecommerce.user.infra.ddb.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.cognito.identity.CognitoIdentityProviderNameParser;
import com.memecommerce.user.port.cognito.service.CognitoUserAttributeCommandPort;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CognitoTriggerWiring {

  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static final String USER_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("USER_OUTBOX_TABLE")).orElse("memeowhub-user-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<PubIdGeneratorImplV1> cachedPubIdGenerator =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<UserFactory> cachedUserFactory =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<UserValidator> cachedUserValidator =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<UserQueryRepositoryV1> cachedUserQueryRepository =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<UserAtomicRepositoryV1> cachedUserAtomicRepository =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<UserServiceV1> cachedUserService =
      new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<CognitoIdentityProviderNameParser>
      cachedIdentityProviderNameParser = new LazyWiring<>(CognitoTriggerWiring.class);
  private static final LazyWiring<PostAuthenticationApplicationServiceV1>
      cachedPostAuthenticationApplicationService = new LazyWiring<>(CognitoTriggerWiring.class);

  private CognitoTriggerWiring() {}

  public static PostConfirmationApplicationServiceV1 postConfirmationApplicationService(
      String userPoolId) {
    return new PostConfirmationTriggerApplicationServiceImplV1(
        userService(ddbClient()), identityProviderNameParser(), cognitoUserAttributeCommandPort(userPoolId));
  }

  private static CognitoUserAttributeCommandPort cognitoUserAttributeCommandPort(String userPoolId) {
    return new CognitoUserAttributeCommandPortImplV1(
        CognitoIdentityProviderClients.create(), userPoolId);
  }

  public static PostAuthenticationApplicationServiceV1 postAuthenticationApplicationService() {
    return cachedPostAuthenticationApplicationService.get(
        () -> new PostAuthenticationTriggerApplicationServiceImplV1(userService(ddbClient())));
  }

  private static UserServiceV1 userService(DynamoDbClient dynamoDbClient) {
    return cachedUserService.get(
        () ->
            new UserServiceImplV1(
                UTC_CLOCK,
                userFactory(),
                userQueryRepository(dynamoDbClient),
                userAtomicRepository(dynamoDbClient)));
  }

  private static UserFactory userFactory() {
    return cachedUserFactory.get(() -> new UserFactory(pubIdGenerator()));
  }

  private static PubIdGeneratorImplV1 pubIdGenerator() {
    return cachedPubIdGenerator.get(() -> new PubIdGeneratorImplV1());
  }

  private static UserQueryRepositoryV1 userQueryRepository(DynamoDbClient dynamoDbClient) {
    return cachedUserQueryRepository.get(
        () -> new UserQueryRepositoryImplV1(dynamoDbClient, USERS_TABLE, userValidator()));
  }

  private static UserAtomicRepositoryV1 userAtomicRepository(DynamoDbClient dynamoDbClient) {
    return cachedUserAtomicRepository.get(
        () ->
            new UserAtomicRepositoryImplV1(
                dynamoDbClient, USERS_TABLE, USER_OUTBOX_TABLE, userValidator()));
  }

  private static UserValidator userValidator() {
    return cachedUserValidator.get(() -> new UserValidator());
  }

  private static CognitoIdentityProviderNameParser identityProviderNameParser() {
    return cachedIdentityProviderNameParser.get(
        () -> new CognitoTriggerIdentityParser(objectMapper()));
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
