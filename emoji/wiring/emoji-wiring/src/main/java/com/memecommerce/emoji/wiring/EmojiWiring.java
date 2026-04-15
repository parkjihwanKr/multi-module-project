package com.memecommerce.emoji.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.emoji.app.EmojiApplicationServiceImplV1;
import com.memecommerce.emoji.domain.factory.EmojiFactory;
import com.memecommerce.emoji.infra.export.EmojiQueryOutboundPortImplV1;
import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.repository.EmojiAtomicRepositoryImplV1;
import com.memecommerce.emoji.infra.repository.EmojiQueryRepositoryImplV2;
import com.memecommerce.emoji.infra.service.EmojiCommandServiceImplV1;
import com.memecommerce.emoji.infra.service.EmojiQueryServiceImplV1;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.repository.EmojiAtomicRepositoryV1;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.service.EmojiCommandServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiWiring {
  private EmojiWiring() {}

  private static final String EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("EMOJIS_TABLE"))
          .orElse("memecommerce-emojis");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile DynamoDbEnhancedClient cachedEnhanced;
  private static volatile Clock cachedClock;

  private static volatile EmojiFactory cachedFactory;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile EmojiCursorCodec emojiCursorCodec;
  private static volatile EmojiQueryRepositoryV2 cachedQueryRepository;
  private static volatile EmojiAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile EmojiQueryServiceV1 cachedQueryService;
  private static volatile EmojiCommandServiceV1 cachedCommandService;
  private static volatile EmojiApplicationServiceV1 cachedApplicationService;
  private static volatile EmojiQueryOutboundPortV1 cachedQueryOutboundPort;

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedDdb == null) {
        cachedDdb = AwsClients.DDB;
      }
      return cachedDdb;
    }
  }

  private static DynamoDbEnhancedClient enhanced() {
    DynamoDbEnhancedClient local = cachedEnhanced;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedEnhanced == null) {
        cachedEnhanced = AwsClients.ENH;
      }
      return cachedEnhanced;
    }
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedClock == null) {
        cachedClock = Clock.systemUTC();
      }
      return cachedClock;
    }
  }

  private static EmojiFactory factory() {
    EmojiFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new EmojiFactory();
      }
      return cachedFactory;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static EmojiCursorCodec cursorCodec(){
    EmojiCursorCodec local = emojiCursorCodec;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (emojiCursorCodec == null) {
        emojiCursorCodec = new EmojiCursorCodec(objectMapper());
      }
      return emojiCursorCodec;
    }
  }

  public static EmojiQueryRepositoryV2 queryRepository() {
    EmojiQueryRepositoryV2 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new EmojiQueryRepositoryImplV2(EMOJIS_TABLE, ddb(), cursorCodec());
      }
      return cachedQueryRepository;
    }
  }
  public static EmojiAtomicRepositoryV1 atomicRepository() {
    EmojiAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository = new EmojiAtomicRepositoryImplV1(
            EMOJIS_TABLE,
            ddb());
      }
      return cachedAtomicRepository;
    }
  }

  public static EmojiQueryServiceV1 queryService() {
    EmojiQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;

      cachedQueryService = new EmojiQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  public static EmojiCommandServiceV1 commandService() {
    EmojiCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;

      cachedCommandService = new EmojiCommandServiceImplV1(
          clock(),
          factory(),
          atomicRepository());
      return cachedCommandService;
    }
  }

  public static EmojiQueryOutboundPortV1 queryOutboundPort() {
    EmojiQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort = new EmojiQueryOutboundPortImplV1(queryRepository());
      return cachedQueryOutboundPort;
    }
  }

  public static EmojiApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort
  ) {
    EmojiApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (EmojiWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new EmojiApplicationServiceImplV1(
          userQueryOutboundPort,
          fileOutboundPort,
          queryService(),
          commandService());
      return cachedApplicationService;
    }
  }
}
