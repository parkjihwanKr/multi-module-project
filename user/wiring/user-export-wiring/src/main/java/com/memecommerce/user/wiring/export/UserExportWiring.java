package com.memecommerce.user.wiring.export;

import com.memecommerce.user.infra.export.repository.UserQueryDdbAdapterImplV1;
import com.memecommerce.user.infra.export.service.UserQueryOutboundPortImplV1;
import com.memecommerce.user.infra.export.validator.UserOutboundValidator;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class UserExportWiring {
  private UserExportWiring(){}
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile UserQueryOutboundPortV1 cachedPort;
  private static volatile UserQueryDdbAdapterImplV1 cachedOutboundDdbPort;
  private static volatile UserOutboundValidator cachedValidator;
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (UserExportWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION"))
                    .orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (UserExportWiring.class) {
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
        .retryStrategy(
            StandardRetryStrategy.builder()
                .maxAttempts(2)
                .build())
        .build();
  }

  public static UserQueryOutboundPortV1 useOutboundPort(){
    UserQueryOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserExportWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserQueryOutboundPortImplV1(useOutboundPortDdb());
      }
      return cachedPort;
    }
  }

  public static UserQueryOutboundPortV1 useOutboundPort(DynamoDbClient dynamoDbClient) {
    return new UserQueryOutboundPortImplV1(
        new UserQueryDdbAdapterImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  public static UserQueryDdbAdapterImplV1 useOutboundPortDdb() {
    UserQueryDdbAdapterImplV1 local = cachedOutboundDdbPort;
    if (local != null)
      return local;

    synchronized (UserExportWiring.class) {
      if (cachedOutboundDdbPort == null) {
        cachedOutboundDdbPort
            = new UserQueryDdbAdapterImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedOutboundDdbPort;
    }
  }

  public static UserOutboundValidator validator() {
    UserOutboundValidator local = cachedValidator;
    if (local != null)
      return local;

    synchronized (UserExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
