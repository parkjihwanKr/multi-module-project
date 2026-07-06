package com.memecommerce.post.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.post.infra.export.repository.PostCommandOutboundDdbAdapterV1;
import com.memecommerce.post.infra.export.repository.PostQueryOutboundDdbAdapterV1;
import com.memecommerce.post.infra.export.service.PostCommandOutboundPortImplV1;
import com.memecommerce.post.infra.export.service.PostQueryOutboundPortImplV1;
import com.memecommerce.post.infra.export.validator.PostOutboundValidator;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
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
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile PostQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile PostCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile PostQueryOutboundDdbAdapterV1 cachedQueryOutboundDdbAdapter;
  private static volatile PostCommandOutboundDdbAdapterV1 cachedCommandOutboundDdbAdapter;
  private static volatile PostOutboundValidator cachedValidator;

  public static PostQueryOutboundPortV1 queryOutboundPort(){
    PostQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (PostExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new PostQueryOutboundPortImplV1(queryAdapter());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static PostQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient){
    return new PostQueryOutboundPortImplV1(
        new PostQueryOutboundDdbAdapterV1(dynamoDbClient, POST_TABLE, validator())
    );
  }

  public static PostCommandOutboundPortV1 commandOutboundPort(){
    PostCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (PostExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new PostCommandOutboundPortImplV1(commandAdapter());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static PostCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    return new PostCommandOutboundPortImplV1(
        new PostCommandOutboundDdbAdapterV1(dynamoDbClient, POST_TABLE));
  }

  private static PostQueryOutboundDdbAdapterV1 queryAdapter() {
    PostQueryOutboundDdbAdapterV1 local = cachedQueryOutboundDdbAdapter;
    if (local != null) return local;

    synchronized (PostExportWiring.class) {
      if (cachedQueryOutboundDdbAdapter == null) {
        cachedQueryOutboundDdbAdapter = new PostQueryOutboundDdbAdapterV1(
            ddbClient(), POST_TABLE, validator());
      }
      return cachedQueryOutboundDdbAdapter;
    }
  }

  private static PostCommandOutboundDdbAdapterV1 commandAdapter() {
    PostCommandOutboundDdbAdapterV1 local = cachedCommandOutboundDdbAdapter;
    if (local != null) return local;

    synchronized (PostExportWiring.class) {
      if (cachedCommandOutboundDdbAdapter == null) {
        cachedCommandOutboundDdbAdapter = new PostCommandOutboundDdbAdapterV1(
            ddbClient(), POST_TABLE);
      }
      return cachedCommandOutboundDdbAdapter;
    }
  }

  private static PostOutboundValidator validator(){
    PostOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PostExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PostOutboundValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (PostExportWiring.class) {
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
}
