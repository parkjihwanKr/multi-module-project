package com.memecommerce.reaction.wiring;

import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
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
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ReactionWiring {
  private ReactionWiring(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("REACTION_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-reactions");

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
  
  public static Clock clock(){
    return PlatformClocks.utc();
  }

  public static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  public static ReactionFactory factory() {
    ReactionFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new ReactionFactory();
      }
      return cachedFactory;
    }
  }

  public static ReactionValidator validator() {
    ReactionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new ReactionValidator();
      }
      return cachedValidator;
    }
  }

  public static ReactionQueryRepositoryV1 queryRepository() {
    ReactionQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new ReactionQueryRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  public static ReactionTxnRepositoryV1 txnRepository() {
    ReactionTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository =
            new ReactionTxnRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedTxnRepository;
    }
  }

  public static ReactionTxnServiceV1 txnService() {
    ReactionTxnServiceV1 local = cachedTxnService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService = new ReactionTxnServiceImplV1(clock(), factory(), txnRepository());
      }
      return cachedTxnService;
    }
  }

  public static ReactionQueryServiceV1 queryService() {
    ReactionQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new ReactionQueryServiceImplV1(queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static ReactionPolicies policies() {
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

  public static ReactionCompensateApplicationServiceV1 compensateApplicationService(
      PostCommandOutboundPortV1 postCommandOutboundPort,
      CommentCommandOutboundPortV1 commentCommandOutboundPort) {
    ReactionCompensateApplicationServiceV1 local = cachedCompensateApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedCompensateApplicationService == null) {
        cachedCompensateApplicationService =
            new ReactionCompensateApplicationServiceImplV1(
                txnService(),
                postCommandOutboundPort,
                commentCommandOutboundPort);
      }
      return cachedCompensateApplicationService;
    }
  }

  public static ReactionCleanupApplicationServiceV1 cleanupApplicationService() {
    ReactionCleanupApplicationServiceV1 local = cachedCleanupApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedCleanupApplicationService == null) {
        cachedCleanupApplicationService =
            new ReactionCleanupApplicationServiceImplV1(queryService(), txnService());
      }
      return cachedCleanupApplicationService;
    }
  }

  public static ReactionApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      PostQueryOutboundPortV1 postQueryOutboundPort,
      PostCommandOutboundPortV1 postCommandOutboundPort,
      CommentQueryOutboundPortV1 commentQueryOutboundPort,
      CommentCommandOutboundPortV1 commentCommandOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort) {
    ReactionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ReactionWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new ReactionApplicationServiceImplV1(
                policies(),
                userQueryOutboundPort,
                postQueryOutboundPort,
                postCommandOutboundPort,
                commentQueryOutboundPort,
                commentCommandOutboundPort,
                memeEmojiQueryOutboundPort,
                emojiQueryOutboundPort,
                queryService(),
                txnService(),
                compensateApplicationService(
                    postCommandOutboundPort,
                    commentCommandOutboundPort));
      }
      return cachedApplicationService;
    }
  }

}
