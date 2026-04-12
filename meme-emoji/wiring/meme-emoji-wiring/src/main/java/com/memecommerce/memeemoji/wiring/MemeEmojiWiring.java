package com.memecommerce.memeemoji.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceImplV1;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiAtomicRepositoryImplV1;
import com.memecommerce.memeemoji.infra.repository.MemeEmojiQueryRepositoryImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiCommandServiceImplV1;
import com.memecommerce.memeemoji.infra.service.MemeEmojiQueryServiceImplV1;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.policy.GetMemeEmojiPolicy;
import com.memecommerce.memeemoji.policy.GetMemeEmojiPolicyImplV1;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.policy.MemeEmojiPoliciesImplV1;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiWiring {
  private MemeEmojiWiring() {}

  private static final String MEME_EMOJIS_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJIS_TABLE"))
          .orElse("memecommerce-meme-emojis");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile String cachedMemeEmojisTableName;
  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile MemeEmojiFactory cachedMemeFactory;
  private static volatile MemeEmojiApplicationServiceV1 cachedApplicationService;
  private static volatile MemeEmojiPolicies cachedMemeEmojiPolicies;
  private static volatile GetMemeEmojiPolicy cachedGetMemeEmojiPolicy;
  private static volatile MemeEmojiQueryServiceV1 cachedQueryService;
  private static volatile MemeEmojiCommandServiceV1 cachedCommandService;
  private static volatile MemeEmojiValidator cachedValidator;
  private static volatile MemeEmojiQueryRepositoryV1 cachedQueryRepository;
  private static volatile MemeEmojiAtomicRepositoryV1 cachedAtomicRepository;

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedDdb == null) {
        cachedDdb = AwsClients.DDB;
      }
      return cachedDdb;
    }
  }

  public static DynamoDbClient dynamoDbClient() {
    return ddb();
  }

  public static String tableName() {
    String local = cachedMemeEmojisTableName;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeEmojisTableName == null) {
        cachedMemeEmojisTableName =
            requireNonBlank("MEME_EMOJIS_TABLE", MEME_EMOJIS_TABLE);
      }
      return cachedMemeEmojisTableName;
    }
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedClock == null) {
        cachedClock = Clock.systemUTC();
      }
      return cachedClock;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  public static MemeEmojiFactory factory() {
    MemeEmojiFactory local = cachedMemeFactory;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeFactory == null) {
        cachedMemeFactory = new MemeEmojiFactory();
      }
      return cachedMemeFactory;
    }
  }

  public static MemeEmojiValidator validator() {
    MemeEmojiValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeEmojiValidator();
      }
      return cachedValidator;
    }
  }

  public static MemeEmojiPolicies memeEmojiPolicy() {
    MemeEmojiPolicies local = cachedMemeEmojiPolicies;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedMemeEmojiPolicies == null) {
        cachedMemeEmojiPolicies = new MemeEmojiPoliciesImplV1(getMemeEmojiPolicy());
      }
      return cachedMemeEmojiPolicies;
    }
  }

  public static GetMemeEmojiPolicy getMemeEmojiPolicy() {
    GetMemeEmojiPolicy local = cachedGetMemeEmojiPolicy;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedGetMemeEmojiPolicy == null) {
        cachedGetMemeEmojiPolicy = new GetMemeEmojiPolicyImplV1();
      }
      return cachedGetMemeEmojiPolicy;
    }
  }

  public static MemeEmojiQueryRepositoryV1 queryRepository() {
    MemeEmojiQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new MemeEmojiQueryRepositoryImplV1(
            dynamoDbClient(),
            tableName(),
            objectMapper(),
            validator());
      }
      return cachedQueryRepository;
    }
  }

  public static MemeEmojiAtomicRepositoryV1 atomicRepository() {
    MemeEmojiAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository = new MemeEmojiAtomicRepositoryImplV1(
            dynamoDbClient(),
            tableName(),
            validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static MemeEmojiQueryServiceV1 queryService() {
    MemeEmojiQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new MemeEmojiQueryServiceImplV1(queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static MemeEmojiCommandServiceV1 commandService() {
    MemeEmojiCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new MemeEmojiCommandServiceImplV1(
            clock(),
            factory(),
            atomicRepository());
      }
      return cachedCommandService;
    }
  }

  public static MemeEmojiApplicationServiceV1 applicationService(
      MemeQueryOutboundPortV1 memeQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort) {
    MemeEmojiApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (MemeEmojiWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new MemeEmojiApplicationServiceImplV1(
            queryService(),
            commandService(),
            memeEmojiPolicy(),
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            fileOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
