package com.memecommerce.user.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.user.infra.export.repository.UserQueryDdbAdapterImplV1;
import com.memecommerce.user.infra.export.service.UserQueryOutboundPortImplV1;
import com.memecommerce.user.infra.export.validator.UserOutboundValidator;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(UserExportWiring.class);
  private static final LazyWiring<UserQueryOutboundPortV1> cachedPort =
      new LazyWiring<>(UserExportWiring.class);
  private static final LazyWiring<UserQueryDdbAdapterImplV1> cachedOutboundDdbPort =
      new LazyWiring<>(UserExportWiring.class);
  private static final LazyWiring<UserOutboundValidator> cachedValidator =
      new LazyWiring<>(UserExportWiring.class);

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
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
        .retryStrategy(
            StandardRetryStrategy.builder()
                .maxAttempts(2)
                .build())
        .build();
  }

  public static UserQueryOutboundPortV1 useOutboundPort() {
    return cachedPort.get(() -> new UserQueryOutboundPortImplV1(useOutboundPortDdb()));
  }

  public static UserQueryOutboundPortV1 useOutboundPort(DynamoDbClient dynamoDbClient) {
    return new UserQueryOutboundPortImplV1(
        new UserQueryDdbAdapterImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static UserQueryDdbAdapterImplV1 useOutboundPortDdb() {
    return cachedOutboundDdbPort.get(
        () -> new UserQueryDdbAdapterImplV1(ddbClient(), ENV_TABLE, validator()));
  }

  private static UserOutboundValidator validator() {
    return cachedValidator.get(() -> new UserOutboundValidator());
  }
}
