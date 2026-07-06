package com.memecommerce.reaction.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import com.memecommerce.comment.wiring.export.CommentExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.wiring.export.PostExportWiring;
import com.memecommerce.reaction.app.ReactionApplicationServiceImplV1;
import com.memecommerce.reaction.app.ReactionCleanupApplicationServiceImplV1;
import com.memecommerce.reaction.app.ReactionCompensateApplicationServiceImplV1;
import com.memecommerce.reaction.app.policy.ReactionPolicies;
import com.memecommerce.reaction.app.policy.cancel.CancelReactionPolicyImplV1;
import com.memecommerce.reaction.app.policy.create.CreateReactionPolicyImplV1;
import com.memecommerce.reaction.app.policy.get.GetReactionSummaryPagePolicyImplV1;
import com.memecommerce.reaction.app.policy.patch.PatchReactionPolicyImplV1;
import com.memecommerce.reaction.domain.factory.ReactionFactory;
import com.memecommerce.reaction.infra.repository.ReactionQueryRepositoryImplV1;
import com.memecommerce.reaction.infra.repository.ReactionTxnRepositoryImplV1;
import com.memecommerce.reaction.infra.service.ReactionQueryServiceImplV1;
import com.memecommerce.reaction.infra.service.ReactionTxnServiceImplV1;
import com.memecommerce.reaction.infra.validator.ReactionValidator;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.app.ReactionCleanupApplicationServiceV1;
import com.memecommerce.reaction.port.app.ReactionCompensateApplicationServiceV1;
import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
import com.memecommerce.reaction.port.respository.ReactionTxnRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.port.service.ReactionTxnServiceV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ReactionWiring {
  private ReactionWiring(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("REACTION_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-reactions");
  private static final String POST_TABLE =
      Optional.ofNullable(System.getenv("POST_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-posts");
  private static final String COMMENT_TABLE =
      Optional.ofNullable(System.getenv("COMMENT_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-comments");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile ReactionFactory cachedFactory;
  private static volatile ReactionValidator cachedValidator;
  private static volatile ReactionTxnRepositoryV1 cachedTxnRepository;
  private static volatile ReactionQueryRepositoryV1 cachedQueryRepository;
  private static volatile ReactionTxnServiceV1 cachedTxnService;
  private static volatile ReactionQueryServiceV1 cachedQueryService;
  private static volatile ReactionCompensateApplicationServiceV1 cachedCompensateApplicationService;
  private static volatile ReactionCleanupApplicationServiceV1 cachedCleanupApplicationService;
  private static volatile ReactionPolicies cachedPolicies;
  private static volatile ReactionApplicationServiceV1 cachedApplicationService;
  
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ReactionFactory factory() {
    ReactionFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new ReactionFactory();
      }
      return cachedFactory;
    }
  }

  private static ReactionValidator validator() {
    ReactionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new ReactionValidator();
      }
      return cachedValidator;
    }
  }

  private static ReactionQueryRepositoryV1 queryRepository(DynamoDbClient dynamoDbClient) {
    ReactionQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new ReactionQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  private static ReactionTxnRepositoryV1 txnRepository(DynamoDbClient dynamoDbClient) {
    ReactionTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository =
            new ReactionTxnRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator());
      }
      return cachedTxnRepository;
    }
  }

  private static ReactionTxnServiceV1 txnService(DynamoDbClient dynamoDbClient) {
    ReactionTxnServiceV1 local = cachedTxnService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService = new ReactionTxnServiceImplV1(clock(), factory(), txnRepository(dynamoDbClient));
      }
      return cachedTxnService;
    }
  }

  private static ReactionQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    ReactionQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new ReactionQueryServiceImplV1(queryRepository(dynamoDbClient));
      }
      return cachedQueryService;
    }
  }

  private static ReactionPolicies policies() {
    ReactionPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedPolicies == null) {
        cachedPolicies =
            new ReactionPolicies(
                new CreateReactionPolicyImplV1(),
                new CancelReactionPolicyImplV1(),
                new GetReactionSummaryPagePolicyImplV1(),
                new PatchReactionPolicyImplV1());
      }
      return cachedPolicies;
    }
  }

  private static ReactionCompensateApplicationServiceV1 compensateApplicationService(
      PostCommandOutboundPortV1 postCommandOutboundPort,
      CommentCommandOutboundPortV1 commentCommandOutboundPort) {
    ReactionCompensateApplicationServiceV1 local = cachedCompensateApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedCompensateApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedCompensateApplicationService =
            new ReactionCompensateApplicationServiceImplV1(
                txnService(dynamoDbClient),
                PostExportWiring.commandOutboundPort(dynamoDbClient),
                CommentExportWiring.commandOutboundPort(dynamoDbClient));
      }
      return cachedCompensateApplicationService;
    }
  }

  public static ReactionCleanupApplicationServiceV1 cleanupApplicationService() {
    ReactionCleanupApplicationServiceV1 local = cachedCleanupApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedCleanupApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedCleanupApplicationService =
            new ReactionCleanupApplicationServiceImplV1(queryService(dynamoDbClient), txnService(dynamoDbClient));
      }
      return cachedCleanupApplicationService;
    }
  }

  public static ReactionApplicationServiceV1 applicationService() {
    ReactionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService =
            new ReactionApplicationServiceImplV1(
                policies(),
                UserExportWiring.useOutboundPort(dynamoDbClient),
                PostExportWiring.queryOutboundPort(dynamoDbClient),
                PostExportWiring.commandOutboundPort(dynamoDbClient),
                CommentExportWiring.queryOutboundPort(dynamoDbClient),
                CommentExportWiring.commandOutboundPort(dynamoDbClient),
                MemeEmojiExportWiring.outboundPort(dynamoDbClient),
                EmojiExportWiring.queryOutboundPort(dynamoDbClient),
                queryService(dynamoDbClient),
                txnService(dynamoDbClient),
                compensateApplicationService(
                    PostExportWiring.commandOutboundPort(),
                    CommentExportWiring.commandOutboundPort()));
      }
      return cachedApplicationService;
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

    synchronized (ReactionWiring.class) {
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
