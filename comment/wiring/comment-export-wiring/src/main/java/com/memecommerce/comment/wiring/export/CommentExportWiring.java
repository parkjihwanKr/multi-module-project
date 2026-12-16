package com.memecommerce.comment.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.comment.infra.export.infra.repository.CommentCommandOutboundDdbAdapterV1;
import com.memecommerce.comment.infra.export.infra.repository.CommentQueryOutboundDdbAdapterV1;
import com.memecommerce.comment.infra.export.infra.service.CommentCommandOutboundPortImplV1;
import com.memecommerce.comment.infra.export.infra.service.CommentQueryOutboundPortImplV1;
import com.memecommerce.comment.infra.export.infra.validator.CommentOutboundValidator;
import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.service.CommentQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommentExportWiring {
  private CommentExportWiring(){}
  private static final String COMMENT_TABLE =
      Optional.ofNullable(System.getenv("COMMENT_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-comments");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(CommentExportWiring.class);
  private static final LazyWiring<CommentQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(CommentExportWiring.class);
  private static final LazyWiring<CommentCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(CommentExportWiring.class);
  private static final LazyWiring<CommentQueryOutboundDdbAdapterV1> cachedQueryOutboundDdbAdapter =
      new LazyWiring<>(CommentExportWiring.class);
  private static final LazyWiring<CommentCommandOutboundDdbAdapterV1>
      cachedCommandOutboundDdbAdapter = new LazyWiring<>(CommentExportWiring.class);
  private static final LazyWiring<CommentOutboundValidator> cachedValidator =
      new LazyWiring<>(CommentExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommentQueryOutboundPortV1 queryOutboundPort() {
    return cachedQueryOutboundPort.get(
        () -> new CommentQueryOutboundPortImplV1(queryAdapter(ddbClient())));
  }

  public static CommentQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient){
    return new CommentQueryOutboundPortImplV1(queryAdapter(dynamoDbClient));
  }

  public static CommentCommandOutboundPortV1 commandOutboundPort() {
    return cachedCommandOutboundPort.get(
        () -> new CommentCommandOutboundPortImplV1(clock(), commandAdapter(ddbClient())));
  }

  public static CommentCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    return new CommentCommandOutboundPortImplV1(clock(), commandAdapter(dynamoDbClient));
  }

  private static CommentQueryOutboundDdbAdapterV1 queryAdapter(DynamoDbClient dynamoDbClient) {
    return cachedQueryOutboundDdbAdapter.get(
        () -> new CommentQueryOutboundDdbAdapterV1(dynamoDbClient, COMMENT_TABLE, validator()));
  }

  private static CommentCommandOutboundDdbAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundDdbAdapter.get(
        () -> new CommentCommandOutboundDdbAdapterV1(dynamoDbClient, COMMENT_TABLE, validator()));
  }

  private static CommentOutboundValidator validator() {
    return cachedValidator.get(() -> new CommentOutboundValidator());
  }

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
}
