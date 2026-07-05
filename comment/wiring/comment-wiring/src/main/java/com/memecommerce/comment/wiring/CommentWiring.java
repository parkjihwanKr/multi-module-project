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
import com.memecommerce.comment.infra.repository.CommentQueryRepositoryImplV1;
import com.memecommerce.comment.infra.repository.CommentTxnRepositoryImplV1;
import com.memecommerce.comment.infra.service.CommentQueryServiceImplV1;
import com.memecommerce.comment.infra.service.CommentTxnServiceImplV1;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.export.CommentCommandOutboundPortV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.repository.CommentTxnRepositoryV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.service.CommentTxnServiceV1;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.post.infra.export.PostCommandOutboundPortImplV1;
import com.memecommerce.post.infra.export.PostQueryOutboundPortImplV1;
import com.memecommerce.post.infra.repository.PostQueryRepositoryImplV1;
import com.memecommerce.post.infra.repository.PostTxnRepositoryImplV1;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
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

public final class CommentWiring {
  private CommentWiring(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("COMMENT_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-comments");
  private static final String POST_TABLE =
      Optional.ofNullable(System.getenv("POST_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-posts");

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CommentFactory cachedFactory;
  private static volatile CommentValidator cachedValidator;
  private static volatile CommentTxnRepositoryV1 cachedTxnRepository;
  private static volatile CommentQueryRepositoryV1 cachedQueryRepository;
  private static volatile CommentTxnServiceV1 cachedTxnService;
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
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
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

  public static CommentTxnRepositoryV1 txnRepository() {
    CommentTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository =
            new CommentTxnRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedTxnRepository;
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

  public static CommentTxnServiceV1 txnService() {
    CommentTxnServiceV1 local = cachedTxnService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService =
            new CommentTxnServiceImplV1(clock(), factory(), txnRepository());
      }
      return cachedTxnService;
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
        cachedCommandOutboundPort = new CommentCommandOutboundPortImplV1(clock(), txnRepository());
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

  public static CommentApplicationServiceV1 applicationService() {
    CommentApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new CommentApplicationServiceImplV1(
                postQueryOutboundPort(),
                postCommandOutboundPort(),
                txnService(),
                queryService(),
                policies(),
                UserExportWiring.useOutboundPort(ddbClient()));
      }
      return cachedApplicationService;
    }
  }

  public static ReplyApplicationServiceV1 replyApplicationService(){
    ReplyApplicationServiceV1 local = cachedReplyApplicationService;
    if (local != null) return local;

    synchronized (CommentWiring.class) {
      if (cachedReplyApplicationService == null) {
        cachedReplyApplicationService = new ReplyApplicationServiceImplV1(
            txnService(),
            queryService(),
            policies(),
            postQueryOutboundPort(),
            postCommandOutboundPort(),
            UserExportWiring.useOutboundPort(ddbClient()));
      }
      return cachedReplyApplicationService;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CommentWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (CommentWiring.class) {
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

  private static PostQueryOutboundPortV1 postQueryOutboundPort() {
    return new PostQueryOutboundPortImplV1(
        new PostQueryRepositoryImplV1(ddbClient(), POST_TABLE, new PostValidator()));
  }

  private static PostCommandOutboundPortV1 postCommandOutboundPort() {
    return new PostCommandOutboundPortImplV1(
        new PostTxnRepositoryImplV1(ddbClient(), POST_TABLE, new PostValidator()));
  }
}
