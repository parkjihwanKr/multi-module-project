package com.memecommerce.comment.wiring;

import com.memecommerce.comment.app.CommentApplicationServiceImplV1;
import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.app.policy.create.CreateCommentPolicy;
import com.memecommerce.comment.app.policy.create.CreateCommentPolicyImplV1;
import com.memecommerce.comment.app.policy.profanity.CommentContentPolicyImplV1;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.infra.repository.CommentAtomicRepositoryImplV1;
import com.memecommerce.comment.infra.repository.CommentQueryRepositoryImplV1;
import com.memecommerce.comment.infra.service.CommentCommandServiceImplV1;
import com.memecommerce.comment.infra.service.CommentQueryServiceImplV1;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.service.CommentCommandServiceV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CommentWiring {
  private CommentWiring(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElse("memecommerce-comments");

  private static volatile CommentFactory cachedFactory;
  private static volatile CommentValidator cachedValidator;
  private static volatile CommentAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile CommentQueryRepositoryV1 cachedQueryRepository;
  private static volatile CommentCommandServiceV1 cachedCommandService;
  private static volatile CommentQueryServiceV1 cachedQueryService;
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile CommentContentPolicy cachedCommentContentPolicy;
  private static volatile CreateCommentPolicy cachedCreateCommentPolicy;
  private static volatile CommentPolicies cachedPolicies;
  private static volatile CommentApplicationServiceV1 cachedApplicationService;

  public static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  public static Clock clock(){
    return PlatformClocks.utc();
  }

  public static CommentFactory factory() {
    CommentFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new CommentFactory();
      }
      return cachedFactory;
    }
  }

  public static CommentValidator validator() {
    CommentValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new CommentValidator();
      }
      return cachedValidator;
    }
  }

  public static CommentAtomicRepositoryV1 atomicRepository() {
    CommentAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository =
            new CommentAtomicRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedAtomicRepository;
    }
  }

  public static CommentQueryRepositoryV1 queryRepository() {
    CommentQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new CommentQueryRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  public static CommentCommandServiceV1 commandService() {
    CommentCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService =
            new CommentCommandServiceImplV1(clock(), factory(), atomicRepository());
      }
      return cachedCommandService;
    }
  }

  public static CommentQueryServiceV1 queryService() {
    CommentQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new CommentQueryServiceImplV1(queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static CommentContentPolicy commentContentPolicy() {
    CommentContentPolicy local = cachedCommentContentPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedCommentContentPolicy == null) {
        cachedCommentContentPolicy = new CommentContentPolicyImplV1(profanityFilter());
      }
      return cachedCommentContentPolicy;
    }
  }

  public static CreateCommentPolicy createCommentPolicy() {
    CreateCommentPolicy local = cachedCreateCommentPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedCreateCommentPolicy == null) {
        cachedCreateCommentPolicy = new CreateCommentPolicyImplV1(commentContentPolicy());
      }
      return cachedCreateCommentPolicy;
    }
  }

  public static CommentPolicies policies() {
    CommentPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedPolicies == null) {
        cachedPolicies = new CommentPolicies(createCommentPolicy());
      }
      return cachedPolicies;
    }
  }

  private static ProfanityFilter profanityFilter() {
    ProfanityFilter local = cachedProfanityFilter;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedProfanityFilter == null) {
        cachedProfanityFilter = ProfanityFilter.defaultFilter();
      }
      return cachedProfanityFilter;
    }
  }

  public static CommentApplicationServiceV1 applicationService(
      PostQueryOutboundPortV1 postQueryOutboundPort,
      PostCommandOutboundPortV1 postCommandOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    CommentApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new CommentApplicationServiceImplV1(
                postQueryOutboundPort,
                postCommandOutboundPort,
                commandService(),
                queryService(),
                policies(),
                userQueryOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
