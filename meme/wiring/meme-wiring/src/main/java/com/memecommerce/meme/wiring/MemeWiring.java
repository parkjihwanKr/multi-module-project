package com.memecommerce.meme.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.meme.app.MemeApplicationServiceImplV1;
import com.memecommerce.meme.domain.entity.MemeFactoryV2;
import com.memecommerce.meme.infra.export.MemeQueryOutboundPortImplV1;
import com.memecommerce.meme.infra.repository.MemeAtomicRepositoryImplV1;
import com.memecommerce.meme.infra.repository.MemeQueryRepositoryImplV1;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.infra.service.MemeCommandServiceImplV1;
import com.memecommerce.meme.infra.service.MemeQueryServiceImplV1;
import com.memecommerce.meme.infra.validator.MemeValidator;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.service.MemeQueryServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeWiring {
  private MemeWiring() {}

  private static final String MEMES_TABLE =
      Optional.ofNullable(System.getenv("MEMES_TABLE"))
          .orElse("memecommerce-memes");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile String cachedMemesTableName;

  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile MemeFactoryV2 cachedMemeFactory;
  private static volatile MemeApplicationServiceV1 cachedApplicationService;
  private static volatile MemeQueryServiceV1 cachedQueryService;
  private static volatile MemeCommandServiceV1 cachedCommandService;
  private static volatile MemeQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile MemeValidator cachedValidator;
  private static volatile MemeQueryRepositoryV1 cachedQueryRepository;
  private static volatile MemeAtomicRepositoryV1 cachedAtomicRepository;

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedDdb == null) {
        cachedDdb = AwsClients.DDB;
      }
      return cachedDdb;
    }
  }

  public static DynamoDbClient dynamoDbClient() {
    return ddb();
  }

  public static String memesTableName() {
    String local = cachedMemesTableName;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedMemesTableName == null) {
        cachedMemesTableName = requireNonBlank("MEMES_TABLE", MEMES_TABLE);
      }
      return cachedMemesTableName;
    }
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedClock == null) {
        cachedClock = Clock.systemUTC();
      }
      return cachedClock;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  public static MemeFactoryV2 factory() {
    MemeFactoryV2 local = cachedMemeFactory;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedMemeFactory == null) {
        cachedMemeFactory = new MemeFactoryV2();
      }
      return cachedMemeFactory;
    }
  }

  public static MemeValidator validator() {
    MemeValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeValidator();
      }
      return cachedValidator;
    }
  }

  public static MemeQueryRepositoryV1 queryRepository() {
    MemeQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new MemeQueryRepositoryImplV1(
                dynamoDbClient(),
                memesTableName(),
                objectMapper(),
                validator());
      }
      return cachedQueryRepository;
    }
  }

  public static MemeAtomicRepositoryV1 atomicRepository() {
    MemeAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository =
            new MemeAtomicRepositoryImplV1(
                memesTableName(),
                dynamoDbClient(),
                validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static MemeQueryServiceV1 queryService() {
    MemeQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new MemeQueryServiceImplV1(
            queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static MemeCommandServiceV1 commandService() {
    MemeCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new MemeCommandServiceImplV1(
            clock(),
            factory(),
            atomicRepository());
      }
      return cachedCommandService;
    }
  }

  public static MemeQueryOutboundPortV1 queryOutboundPort() {
    MemeQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new MemeQueryOutboundPortImplV1(queryRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static MemeApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    MemeApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (MemeWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MemeApplicationServiceImplV1(
            queryService(),
            commandService(),
            userQueryOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
