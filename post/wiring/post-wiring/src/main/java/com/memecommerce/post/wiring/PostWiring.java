package com.memecommerce.post.wiring;

import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.post.app.PostApplicationServiceImplV1;
import com.memecommerce.post.app.create.CreatePostApplicationServiceImplV1;
import com.memecommerce.post.app.get.GetPostApplicationServiceImplV1;
import com.memecommerce.post.app.patch.PatchPostApplicationServiceImplV1;
import com.memecommerce.post.app.policy.PostPolicies;
import com.memecommerce.post.app.policy.create.CreatePostPolicy;
import com.memecommerce.post.app.policy.create.CreatePostPolicyImplV1;
import com.memecommerce.post.app.policy.get.GetPostPolicy;
import com.memecommerce.post.app.policy.get.GetPostPolicyImplV1;
import com.memecommerce.post.app.policy.patch.PatchPostPolicy;
import com.memecommerce.post.app.policy.patch.PatchPostPolicyImplV1;
import com.memecommerce.post.app.policy.profanity.PostContentPolicy;
import com.memecommerce.post.app.policy.profanity.PostContentPolicyImplV1;
import com.memecommerce.post.app.policy.softdelete.SoftDeleteOrRestorePostPolicy;
import com.memecommerce.post.app.policy.softdelete.SoftDeleteOrRestorePostPolicyImplV1;
import com.memecommerce.post.app.softdelete.SoftDeleteOrRestorePostApplicationServiceImplV1;
import com.memecommerce.post.domain.factory.PostFactory;
import com.memecommerce.post.infra.export.PostCommandOutboundPortImplV1;
import com.memecommerce.post.infra.export.PostQueryOutboundPortImplV1;
import com.memecommerce.post.infra.repository.PostQueryRepositoryImplV1;
import com.memecommerce.post.infra.repository.PostTxnRepositoryImplV1;
import com.memecommerce.post.infra.service.PostQueryServiceImplV1;
import com.memecommerce.post.infra.service.PostTxnServiceImplV1;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.app.CreatePostApplicationServiceV1;
import com.memecommerce.post.port.app.GetPostApplicationServiceV1;
import com.memecommerce.post.port.app.PatchPostApplicationServiceV1;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.app.SoftDeleteOrRestorePostApplicationServiceV1;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.repository.PostTxnRepositoryV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.service.PostTxnServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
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

public final class PostWiring {
  private PostWiring(){}

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("POST_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-posts");
  private static volatile PostFactory cachedFactory;
  private static volatile PostTxnRepositoryV1 cachedTxnRepository;
  private static volatile PostQueryRepositoryV1 cachedQueryRepository;
  private static volatile PostTxnServiceV1 cachedTxnService;
  private static volatile PostQueryServiceV1 cachedQueryService;
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile PostContentPolicy cachedPostContentPolicy;
  private static volatile CreatePostPolicy cachedCreatePostPolicy;
  private static volatile GetPostPolicy cachedGetPostPolicy;
  private static volatile SoftDeleteOrRestorePostPolicy cachedSoftDeleteOrRestorePostPolicy;
  private static volatile PatchPostPolicy patchPostPolicy;
  private static volatile PostPolicies cachedPolicies;
  private static volatile CreatePostApplicationServiceV1 cachedCreateApplicationService;
  private static volatile GetPostApplicationServiceV1 cachedGetApplicationService;
  private static volatile SoftDeleteOrRestorePostApplicationServiceV1 cachedSoftDeleteOrRestoreApplicationService;
  private static volatile PatchPostApplicationServiceV1 cachedPatchApplicationService;
  private static volatile PostApplicationServiceV1 cachedApplicationService;
  private static volatile PostValidator cachedValidator;
  private static volatile PostQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile PostCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (PostWiring.class) {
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

    synchronized (PostWiring.class) {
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

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }


  public static PostFactory factory(){
    PostFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new PostFactory();
      }
      return cachedFactory;
    }
  }

  public static PostValidator validator(){
    PostValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PostValidator();
      }
      return cachedValidator;
    }
  }

  public static PostTxnRepositoryV1 txnRepository() {
    PostTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedTxnRepository == null) {
        cachedTxnRepository = new PostTxnRepositoryImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedTxnRepository;
    }
  }

  public static PostQueryRepositoryV1 queryRepository() {
    PostQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository
            = new PostQueryRepositoryImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  public static PostTxnServiceV1 txnService() {
    PostTxnServiceV1 local = cachedTxnService;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedTxnService == null) {
        cachedTxnService
            = new PostTxnServiceImplV1(clock(), factory(), txnRepository());
      }
      return cachedTxnService;
    }
  }

  public static PostQueryServiceV1 queryService() {
    PostQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new PostQueryServiceImplV1(queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static PostQueryOutboundPortV1 queryOutboundPort() {
    PostQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new PostQueryOutboundPortImplV1(queryRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static PostCommandOutboundPortV1 commandOutboundPort() {
    PostCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new PostCommandOutboundPortImplV1(txnRepository());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static PostPolicies policies() {
    PostPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedPolicies == null) {
        cachedPolicies = new PostPolicies(
            createPostPolicy(), getPostPolicy(),
            softDeleteOrRestorePostPolicy(), patchPostPolicy());
      }
      return cachedPolicies;
    }
  }

  public static CreatePostPolicy createPostPolicy() {
    CreatePostPolicy local = cachedCreatePostPolicy;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedCreatePostPolicy == null) {
        cachedCreatePostPolicy = new CreatePostPolicyImplV1(postContentPolicy());
      }
      return cachedCreatePostPolicy;
    }
  }

  public static GetPostPolicy getPostPolicy() {
    GetPostPolicy local = cachedGetPostPolicy;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedGetPostPolicy == null) {
        cachedGetPostPolicy = new GetPostPolicyImplV1();
      }
      return cachedGetPostPolicy;
    }
  }

  public static SoftDeleteOrRestorePostPolicy softDeleteOrRestorePostPolicy() {
    SoftDeleteOrRestorePostPolicy local = cachedSoftDeleteOrRestorePostPolicy;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedSoftDeleteOrRestorePostPolicy == null) {
        cachedSoftDeleteOrRestorePostPolicy = new SoftDeleteOrRestorePostPolicyImplV1();
      }
      return cachedSoftDeleteOrRestorePostPolicy;
    }
  }

  public static PatchPostPolicy patchPostPolicy() {
    PatchPostPolicy local = patchPostPolicy;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (patchPostPolicy == null) {
        patchPostPolicy = new PatchPostPolicyImplV1();
      }
      return patchPostPolicy;
    }
  }

  public static PostContentPolicy postContentPolicy() {
    PostContentPolicy local = cachedPostContentPolicy;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedPostContentPolicy == null) {
        cachedPostContentPolicy = new PostContentPolicyImplV1(profanityFilter());
      }
      return cachedPostContentPolicy;
    }
  }

  private static ProfanityFilter profanityFilter() {
    ProfanityFilter local = cachedProfanityFilter;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedProfanityFilter == null) {
        cachedProfanityFilter = ProfanityFilter.defaultFilter();
      }
      return cachedProfanityFilter;
    }
  }

  public static PostApplicationServiceV1 applicationService() {
    PostApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new PostApplicationServiceImplV1(
                createApplicationService(
                    UserExportWiring.useOutboundPort(),
                    FileExportWiring.outboundPort()),
                getApplicationService(
                    UserExportWiring.useOutboundPort()),
                softDeleteOrRestoreApplicationService(
                    UserExportWiring.useOutboundPort()),
                patchApplicationService(
                    UserExportWiring.useOutboundPort(),
                    FileExportWiring.outboundPort()));
      }
      return cachedApplicationService;
    }
  }

  public static CreatePostApplicationServiceV1 createApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort) {
    CreatePostApplicationServiceV1 local = cachedCreateApplicationService;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedCreateApplicationService == null) {
        cachedCreateApplicationService =
            new CreatePostApplicationServiceImplV1(
                txnService(),
                policies(),
                userQueryOutboundPort,
                fileOutboundPort);
      }
      return cachedCreateApplicationService;
    }
  }

  public static GetPostApplicationServiceV1 getApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort
  ) {
    GetPostApplicationServiceV1 local = cachedGetApplicationService;
    if (local != null) return local;

    synchronized (PostWiring.class) {
      if (cachedGetApplicationService == null) {
        cachedGetApplicationService
            = new GetPostApplicationServiceImplV1(
                queryService(),
                policies(),
                userQueryOutboundPort);
      }
      return cachedGetApplicationService;
    }
  }

  public static SoftDeleteOrRestorePostApplicationServiceV1 softDeleteOrRestoreApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    SoftDeleteOrRestorePostApplicationServiceV1 local = cachedSoftDeleteOrRestoreApplicationService;
    if (local != null)
      return local;

    synchronized (PostWiring.class) {
      if (cachedSoftDeleteOrRestoreApplicationService == null) {
        cachedSoftDeleteOrRestoreApplicationService
            = new SoftDeleteOrRestorePostApplicationServiceImplV1(
            queryService(), txnService(), policies(), userQueryOutboundPort);
      }
      return cachedSoftDeleteOrRestoreApplicationService;
    }
  }

  public static PatchPostApplicationServiceV1 patchApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort) {
    PatchPostApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null)
      return local;

    synchronized (PostWiring.class) {
      if (cachedPatchApplicationService == null) {
        cachedPatchApplicationService
            = new PatchPostApplicationServiceImplV1(
            queryService(), txnService(), policies(),
            userQueryOutboundPort, fileOutboundPort);
      }
      return cachedPatchApplicationService;
    }
  }

}
