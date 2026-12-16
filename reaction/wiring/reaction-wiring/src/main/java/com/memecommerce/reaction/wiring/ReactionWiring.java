package com.memecommerce.reaction.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.comment.port.export.service.CommentCommandOutboundPortV1;
import com.memecommerce.comment.wiring.export.CommentExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.emoji.item.entitlement.wiring.consumer.event.EmojiItemEntitlementExportWiring;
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
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionFactory> cachedFactory =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionValidator> cachedValidator =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionTxnRepositoryV1> cachedTxnRepository =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionTxnServiceV1> cachedTxnService =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionQueryServiceV1> cachedQueryService =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionCompensateApplicationServiceV1>
      cachedCompensateApplicationService = new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionCleanupApplicationServiceV1>
      cachedCleanupApplicationService = new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionPolicies> cachedPolicies =
      new LazyWiring<>(ReactionWiring.class);
  private static final LazyWiring<ReactionApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(ReactionWiring.class);

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ReactionFactory factory() {
    return cachedFactory.get(() -> new ReactionFactory());
  }

  private static ReactionValidator validator() {
    return cachedValidator.get(() -> new ReactionValidator());
  }

  private static ReactionQueryRepositoryV1 queryRepository(DynamoDbClient dynamoDbClient) {
    return cachedQueryRepository.get(
        () -> new ReactionQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static ReactionTxnRepositoryV1 txnRepository(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepository.get(
        () -> new ReactionTxnRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static ReactionTxnServiceV1 txnService(DynamoDbClient dynamoDbClient) {
    return cachedTxnService.get(
        () -> new ReactionTxnServiceImplV1(clock(), factory(), txnRepository(dynamoDbClient)));
  }

  private static ReactionQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    return cachedQueryService.get(
        () -> new ReactionQueryServiceImplV1(queryRepository(dynamoDbClient)));
  }

  private static ReactionPolicies policies() {
    return cachedPolicies.get(
        () ->
            new ReactionPolicies(
                new CreateReactionPolicyImplV1(),
                new CancelReactionPolicyImplV1(),
                new GetReactionSummaryPagePolicyImplV1(),
                new PatchReactionPolicyImplV1()));
  }

  private static ReactionCompensateApplicationServiceV1 compensateApplicationService(
      PostCommandOutboundPortV1 postCommandOutboundPort,
      CommentCommandOutboundPortV1 commentCommandOutboundPort) {
    return cachedCompensateApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ReactionCompensateApplicationServiceImplV1(
              txnService(dynamoDbClient),
              PostExportWiring.commandOutboundPort(dynamoDbClient),
              CommentExportWiring.commandOutboundPort(dynamoDbClient));
        });
  }

  public static ReactionCleanupApplicationServiceV1 cleanupApplicationService() {
    return cachedCleanupApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ReactionCleanupApplicationServiceImplV1(
              queryService(dynamoDbClient), txnService(dynamoDbClient));
        });
  }

  public static ReactionApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ReactionApplicationServiceImplV1(
              policies(),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              PostExportWiring.queryOutboundPort(dynamoDbClient),
              PostExportWiring.commandOutboundPort(dynamoDbClient),
              CommentExportWiring.queryOutboundPort(dynamoDbClient),
              CommentExportWiring.commandOutboundPort(dynamoDbClient),
              MemeEmojiExportWiring.outboundPort(dynamoDbClient),
              EmojiExportWiring.queryOutboundPort(dynamoDbClient),
              EmojiItemEntitlementExportWiring.queryOutboundPort(dynamoDbClient),
              queryService(dynamoDbClient),
              txnService(dynamoDbClient),
              compensateApplicationService(
                  PostExportWiring.commandOutboundPort(),
                  CommentExportWiring.commandOutboundPort()));
        });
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
