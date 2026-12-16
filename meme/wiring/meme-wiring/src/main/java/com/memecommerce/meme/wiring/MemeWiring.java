package com.memecommerce.meme.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.meme.app.MemeApplicationServiceImplV1;
import com.memecommerce.meme.app.MemeSnapshotApplicationServiceImplV1;
import com.memecommerce.meme.domain.factory.MemeFactoryV2;
import com.memecommerce.meme.infra.export.MemeQueryOutboundPortImplV1;
import com.memecommerce.meme.infra.repository.MemeAtomicRepositoryImplV1;
import com.memecommerce.meme.infra.repository.MemeQueryRepositoryImplV1;
import com.memecommerce.meme.infra.repository.MemeSnapshotDdbAdapterV1;
import com.memecommerce.meme.infra.service.MemeCommandServiceImplV1;
import com.memecommerce.meme.infra.service.MemeQueryServiceImplV1;
import com.memecommerce.meme.infra.service.MemeSnapshotServiceImplV1;
import com.memecommerce.meme.infra.validator.MemeValidator;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.service.MemeQueryServiceV1;
import com.memecommerce.meme.port.service.MemeSnapshotApplicationServiceV1;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;

public class MemeWiring {
  private MemeWiring() {}

  private static final String MEMES_TABLE =
      Optional.ofNullable(System.getenv("MEMES_TABLE"))
          .orElse("memeowhub-meme");

  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<String> cachedMemesTableName = new LazyWiring<>(MemeWiring.class);

  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(MemeWiring.class);

  private static final LazyWiring<MemeFactoryV2> cachedMemeFactory =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeQueryServiceV1> cachedQueryService =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeCommandServiceV1> cachedCommandService =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeValidator> cachedValidator =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(MemeWiring.class);
  private static final LazyWiring<MemeAtomicRepositoryV1> cachedAtomicRepository =
      new LazyWiring<>(MemeWiring.class);

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  public static String memesTableName() {
    return cachedMemesTableName.get(() -> requireNonBlank("MEMES_TABLE", MEMES_TABLE));
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  public static MemeFactoryV2 factory() {
    return cachedMemeFactory.get(() -> new MemeFactoryV2());
  }

  public static MemeValidator validator() {
    return cachedValidator.get(() -> new MemeValidator());
  }

  public static MemeQueryRepositoryV1 queryRepository() {
    return cachedQueryRepository.get(
        () ->
            new MemeQueryRepositoryImplV1(
                ddbClient(), memesTableName(), objectMapper(), validator()));
  }

  public static MemeAtomicRepositoryV1 atomicRepository() {
    return cachedAtomicRepository.get(
        () -> new MemeAtomicRepositoryImplV1(memesTableName(), ddbClient(), validator()));
  }

  public static MemeQueryServiceV1 queryService() {
    return cachedQueryService.get(() -> new MemeQueryServiceImplV1(queryRepository()));
  }

  public static MemeCommandServiceV1 commandService() {
    return cachedCommandService.get(
        () -> new MemeCommandServiceImplV1(clock(), factory(), atomicRepository()));
  }

  public static MemeQueryOutboundPortV1 queryOutboundPort() {
    return cachedQueryOutboundPort.get(() -> new MemeQueryOutboundPortImplV1(queryRepository()));
  }

  public static MemeApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new MemeApplicationServiceImplV1(
                queryService(), commandService(), UserExportWiring.useOutboundPort(ddbClient())));
  }

  public static MemeSnapshotApplicationServiceV1 snapshotService() {
    String publicSnapshotBucket =
        requireNonBlank("MEME_SNAPSHOT_BUCKET", System.getenv("MEME_SNAPSHOT_BUCKET"));
    return new MemeSnapshotApplicationServiceImplV1(
        new MemeSnapshotServiceImplV1(
            new MemeSnapshotDdbAdapterV1(ddbClient(), memesTableName()),
            S3Client.builder().httpClientBuilder(UrlConnectionHttpClient.builder()).build(),
            objectMapper(), clock(), publicSnapshotBucket));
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
