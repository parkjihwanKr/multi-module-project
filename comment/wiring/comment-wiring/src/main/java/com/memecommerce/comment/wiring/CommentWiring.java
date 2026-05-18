package com.memecommerce.comment.wiring;

import com.memecommerce.comment.app.CommentApplicationServiceImplV1;
import com.memecommerce.comment.app.ReplyApplicationServiceImplV1;
import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.app.policy.create.CreateCommentPolicy;
import com.memecommerce.comment.app.policy.create.CreateCommentPolicyImplV1;
import com.memecommerce.comment.app.policy.create.CreateReplyPolicy;
import com.memecommerce.comment.app.policy.create.CreateReplyPolicyImplV1;
import com.memecommerce.comment.app.policy.get.GetCommentPagePolicy;
import com.memecommerce.comment.app.policy.get.GetCommentPagePolicyImplV1;
import com.memecommerce.comment.app.policy.get.GetReplyPagePolicy;
import com.memecommerce.comment.app.policy.get.GetReplyPagePolicyImplV1;
import com.memecommerce.comment.app.policy.harddelete.HardDeletePolicy;
import com.memecommerce.comment.app.policy.harddelete.HardDeletePolicyImplV1;
import com.memecommerce.comment.app.policy.harddelete.HardDeleteReplyPolicy;
import com.memecommerce.comment.app.policy.harddelete.HardDeleteReplyPolicyImplV1;
import com.memecommerce.comment.app.policy.patch.PatchCommentPolicy;
import com.memecommerce.comment.app.policy.patch.PatchCommentPolicyImplV1;
import com.memecommerce.comment.app.policy.patch.PatchReplyPolicy;
import com.memecommerce.comment.app.policy.patch.PatchReplyPolicyImplV1;
import com.memecommerce.comment.app.policy.profanity.CommentContentPolicyImplV1;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteCommentPolicy;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteCommentPolicyImplV1;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteReplyPolicy;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteReplyPolicyImplV1;
import com.memecommerce.comment.domain.factory.CommentFactory;
import com.memecommerce.comment.infra.export.CommentCommandOutboundPortImplV1;
import com.memecommerce.comment.infra.export.CommentQueryOutboundPortImplV1;
import com.memecommerce.comment.infra.repository.CommentAtomicRepositoryImplV1;
import com.memecommerce.comment.infra.repository.CommentQueryRepositoryImplV1;
import com.memecommerce.comment.infra.service.CommentCommandServiceImplV1;
import com.memecommerce.comment.infra.service.CommentQueryServiceImplV1;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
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
      Optional.ofNullable(System.getenv("COMMENT_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memecommerce-comments");

  private static volatile CommentFactory cachedFactory;
  private static volatile CommentValidator cachedValidator;
  private static volatile CommentAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile CommentQueryRepositoryV1 cachedQueryRepository;
  private static volatile CommentCommandServiceV1 cachedCommandService;
  private static volatile CommentQueryServiceV1 cachedQueryService;
  private static volatile CommentCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile CommentQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile CommentContentPolicy cachedCommentContentPolicy;
  private static volatile CreateCommentPolicy cachedCreateCommentPolicy;
  private static volatile CreateReplyPolicy cachedCreateReplyPolicy;
  private static volatile SoftDeleteCommentPolicy cachedSoftDeleteCommentPolicy;
  private static volatile SoftDeleteReplyPolicy cachedSoftDeleteReplyPolicy;
  private static volatile PatchCommentPolicy cachedPatchCommentPolicy;
  private static volatile PatchReplyPolicy cachedPatchReplyPolicy;
  private static volatile GetCommentPagePolicy cachedGetCommentPagePolicy;
  private static volatile GetReplyPagePolicy cachedGetReplyPagePolicy;
  private static volatile HardDeletePolicy cachedHardDeletePolicy;
  private static volatile HardDeleteReplyPolicy cachedHardDeleteReplyPolicy;
  private static volatile CommentPolicies cachedPolicies;
  private static volatile CommentApplicationServiceV1 cachedApplicationService;
  private static volatile ReplyApplicationServiceV1 cachedReplyApplicationService;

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

  public static CommentQueryOutboundPortV1 queryOutboundPort(){
    CommentQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new CommentQueryOutboundPortImplV1(queryRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static CommentCommandOutboundPortV1 commandOutboundPort() {
    CommentCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new CommentCommandOutboundPortImplV1(clock(), atomicRepository());
      }
      return cachedCommandOutboundPort;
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

  public static CreateReplyPolicy createReplyPolicy() {
    CreateReplyPolicy local = cachedCreateReplyPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedCreateReplyPolicy == null) {
        cachedCreateReplyPolicy = new CreateReplyPolicyImplV1(commentContentPolicy());
      }
      return cachedCreateReplyPolicy;
    }
  }

  public static SoftDeleteCommentPolicy softDeleteCommentPolicy() {
    SoftDeleteCommentPolicy local = cachedSoftDeleteCommentPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedSoftDeleteCommentPolicy == null) {
        cachedSoftDeleteCommentPolicy = new SoftDeleteCommentPolicyImplV1();
      }
      return cachedSoftDeleteCommentPolicy;
    }
  }

  public static SoftDeleteReplyPolicy softDeleteReplyPolicy() {
    SoftDeleteReplyPolicy local = cachedSoftDeleteReplyPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedSoftDeleteReplyPolicy == null) {
        cachedSoftDeleteReplyPolicy = new SoftDeleteReplyPolicyImplV1();
      }
      return cachedSoftDeleteReplyPolicy;
    }
  }

  public static PatchCommentPolicy patchCommentPolicy() {
    PatchCommentPolicy local = cachedPatchCommentPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedPatchCommentPolicy == null) {
        cachedPatchCommentPolicy = new PatchCommentPolicyImplV1(commentContentPolicy());
      }
      return cachedPatchCommentPolicy;
    }
  }

  public static PatchReplyPolicy patchReplyPolicy() {
    PatchReplyPolicy local = cachedPatchReplyPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedPatchReplyPolicy == null) {
        cachedPatchReplyPolicy = new PatchReplyPolicyImplV1(commentContentPolicy());
      }
      return cachedPatchReplyPolicy;
    }
  }

  public static GetCommentPagePolicy getCommentPagePolicy() {
    GetCommentPagePolicy local = cachedGetCommentPagePolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedGetCommentPagePolicy == null) {
        cachedGetCommentPagePolicy = new GetCommentPagePolicyImplV1();
      }
      return cachedGetCommentPagePolicy;
    }
  }

  public static GetReplyPagePolicy getReplyPagePolicy() {
    GetReplyPagePolicy local = cachedGetReplyPagePolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedGetReplyPagePolicy == null) {
        cachedGetReplyPagePolicy = new GetReplyPagePolicyImplV1();
      }
      return cachedGetReplyPagePolicy;
    }
  }

  public static HardDeletePolicy hardDeletePolicy() {
    HardDeletePolicy local = cachedHardDeletePolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedHardDeletePolicy == null) {
        cachedHardDeletePolicy = new HardDeletePolicyImplV1();
      }
      return cachedHardDeletePolicy;
    }
  }

  public static HardDeleteReplyPolicy hardDeleteReplyPolicy() {
    HardDeleteReplyPolicy local = cachedHardDeleteReplyPolicy;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedHardDeleteReplyPolicy == null) {
        cachedHardDeleteReplyPolicy = new HardDeleteReplyPolicyImplV1();
      }
      return cachedHardDeleteReplyPolicy;
    }
  }

  public static CommentPolicies policies() {
    CommentPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedPolicies == null) {
        cachedPolicies =
            new CommentPolicies(
                createCommentPolicy(),
                softDeleteCommentPolicy(),
                patchCommentPolicy(),
                createReplyPolicy(),
                patchReplyPolicy(),
                softDeleteReplyPolicy(),
                getCommentPagePolicy(),
                getReplyPagePolicy(),
                hardDeletePolicy(),
                hardDeleteReplyPolicy());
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

  public static ReplyApplicationServiceV1 replyApplicationService(
      PostCommandOutboundPortV1 postCommandOutboundPort,
      UserQueryOutboundPortV1 userQueryOutboundPort){
    ReplyApplicationServiceV1 local = cachedReplyApplicationService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedReplyApplicationService == null) {
        cachedReplyApplicationService = new ReplyApplicationServiceImplV1(
            commandService(),
            queryService(),
            policies(),
            postCommandOutboundPort,
            userQueryOutboundPort);
      }
      return cachedReplyApplicationService;
    }
  }
}
