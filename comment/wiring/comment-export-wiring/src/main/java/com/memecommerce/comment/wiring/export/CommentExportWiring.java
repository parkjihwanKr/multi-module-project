package com.memecommerce.comment.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.comment.infra.export.infra.repository.CommentCommandOutboundDdbAdapterV1;
import com.memecommerce.comment.infra.export.infra.repository.CommentQueryOutboundDdbAdapterV1;
import com.memecommerce.comment.infra.export.infra.service.CommentCommandOutboundPortImplV1;
import com.memecommerce.comment.infra.export.infra.service.CommentQueryOutboundPortImplV1;
import com.memecommerce.comment.infra.export.infra.validator.CommentOutboundValidator;
import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.service.CommentQueryOutboundPortV1;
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
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CommentQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile CommentCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile CommentQueryOutboundDdbAdapterV1 cachedQueryOutboundDdbAdapter;
  private static volatile CommentCommandOutboundDdbAdapterV1 cachedCommandOutboundDdbAdapter;
  private static volatile CommentOutboundValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommentQueryOutboundPortV1 queryOutboundPort(){
    CommentQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (CommentExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new CommentQueryOutboundPortImplV1(queryAdapter(ddbClient()));
      }
      return cachedQueryOutboundPort;
    }
  }

  public static CommentQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient){
    return new CommentQueryOutboundPortImplV1(queryAdapter(dynamoDbClient));
  }


  public static CommentCommandOutboundPortV1 commandOutboundPort(){
    CommentCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (CommentExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new CommentCommandOutboundPortImplV1(clock(), commandAdapter(ddbClient()));
      }
      return cachedCommandOutboundPort;
    }
  }

  public static CommentCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    return new CommentCommandOutboundPortImplV1(clock(), commandAdapter(dynamoDbClient));
  }

  private static CommentQueryOutboundDdbAdapterV1 queryAdapter(DynamoDbClient dynamoDbClient) {
    CommentQueryOutboundDdbAdapterV1 local = cachedQueryOutboundDdbAdapter;
    if (local != null) return local;

    synchronized (CommentExportWiring.class) {
      if (cachedQueryOutboundDdbAdapter == null) {
        cachedQueryOutboundDdbAdapter = new CommentQueryOutboundDdbAdapterV1(
            dynamoDbClient, COMMENT_TABLE, validator());
      }
      return cachedQueryOutboundDdbAdapter;
    }
  }

  private static CommentCommandOutboundDdbAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    CommentCommandOutboundDdbAdapterV1 local = cachedCommandOutboundDdbAdapter;
    if (local != null) return local;

    synchronized (CommentExportWiring.class) {
      if (cachedCommandOutboundDdbAdapter == null) {
        cachedCommandOutboundDdbAdapter = new CommentCommandOutboundDdbAdapterV1(
            dynamoDbClient, COMMENT_TABLE, validator());
      }
      return cachedCommandOutboundDdbAdapter;
    }
  }

  private static CommentOutboundValidator validator(){
    CommentOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CommentExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new CommentOutboundValidator();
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

    synchronized (CommentExportWiring.class) {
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
