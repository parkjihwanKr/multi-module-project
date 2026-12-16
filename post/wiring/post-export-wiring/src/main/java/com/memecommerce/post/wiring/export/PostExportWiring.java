package com.memecommerce.post.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.post.infra.export.repository.PostCommandOutboundDdbAdapterV1;
import com.memecommerce.post.infra.export.repository.PostQueryOutboundDdbAdapterV1;
import com.memecommerce.post.infra.export.service.PostCommandOutboundPortImplV1;
import com.memecommerce.post.infra.export.service.PostQueryOutboundPortImplV1;
import com.memecommerce.post.infra.export.validator.PostOutboundValidator;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PostExportWiring {
  private PostExportWiring(){}
  private static final String POST_TABLE =
      Optional.ofNullable(System.getenv("POST_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-posts");
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PostExportWiring.class);
  private static final LazyWiring<PostQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(PostExportWiring.class);
  private static final LazyWiring<PostCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(PostExportWiring.class);
  private static final LazyWiring<PostQueryOutboundDdbAdapterV1> cachedQueryOutboundDdbAdapter =
      new LazyWiring<>(PostExportWiring.class);
  private static final LazyWiring<PostCommandOutboundDdbAdapterV1> cachedCommandOutboundDdbAdapter =
      new LazyWiring<>(PostExportWiring.class);
  private static final LazyWiring<PostOutboundValidator> cachedValidator =
      new LazyWiring<>(PostExportWiring.class);

  public static PostQueryOutboundPortV1 queryOutboundPort() {
    return cachedQueryOutboundPort.get(() -> new PostQueryOutboundPortImplV1(queryAdapter()));
  }

  public static PostQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient){
    return new PostQueryOutboundPortImplV1(
        new PostQueryOutboundDdbAdapterV1(dynamoDbClient, POST_TABLE, validator())
    );
  }

  public static PostCommandOutboundPortV1 commandOutboundPort() {
    return cachedCommandOutboundPort.get(() -> new PostCommandOutboundPortImplV1(commandAdapter()));
  }

  public static PostCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    return new PostCommandOutboundPortImplV1(
        new PostCommandOutboundDdbAdapterV1(dynamoDbClient, POST_TABLE));
  }

  private static PostQueryOutboundDdbAdapterV1 queryAdapter() {
    return cachedQueryOutboundDdbAdapter.get(
        () -> new PostQueryOutboundDdbAdapterV1(ddbClient(), POST_TABLE, validator()));
  }

  private static PostCommandOutboundDdbAdapterV1 commandAdapter() {
    return cachedCommandOutboundDdbAdapter.get(
        () -> new PostCommandOutboundDdbAdapterV1(ddbClient(), POST_TABLE));
  }

  private static PostOutboundValidator validator() {
    return cachedValidator.get(() -> new PostOutboundValidator());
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
