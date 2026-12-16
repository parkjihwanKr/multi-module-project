package com.memecommerce.post.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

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
import com.memecommerce.post.port.repository.PostQueryRepositoryV1;
import com.memecommerce.post.port.repository.PostTxnRepositoryV1;
import com.memecommerce.post.port.service.PostQueryServiceV1;
import com.memecommerce.post.port.service.PostTxnServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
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

public final class PostWiring {
  private PostWiring(){}

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("POST_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-posts");
  private static final LazyWiring<PostFactory> cachedFactory = new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostTxnRepositoryV1> cachedTxnRepository =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostTxnServiceV1> cachedTxnService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostQueryServiceV1> cachedQueryService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<ProfanityFilter> cachedProfanityFilter =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostContentPolicy> cachedPostContentPolicy =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<CreatePostPolicy> cachedCreatePostPolicy =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<GetPostPolicy> cachedGetPostPolicy =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<SoftDeleteOrRestorePostPolicy>
      cachedSoftDeleteOrRestorePostPolicy = new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PatchPostPolicy> patchPostPolicy =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostPolicies> cachedPolicies = new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<CreatePostApplicationServiceV1> cachedCreateApplicationService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<GetPostApplicationServiceV1> cachedGetApplicationService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<SoftDeleteOrRestorePostApplicationServiceV1>
      cachedSoftDeleteOrRestoreApplicationService = new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PatchPostApplicationServiceV1> cachedPatchApplicationService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<PostValidator> cachedValidator =
      new LazyWiring<>(PostWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PostWiring.class);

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

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static PostFactory factory() {
    return cachedFactory.get(() -> new PostFactory());
  }

  private static PostValidator validator() {
    return cachedValidator.get(() -> new PostValidator());
  }

  private static PostTxnRepositoryV1 txnRepository() {
    return cachedTxnRepository.get(
        () -> new PostTxnRepositoryImplV1(ddbClient(), ENV_TABLE, validator()));
  }

  private static PostQueryRepositoryV1 queryRepository() {
    return cachedQueryRepository.get(
        () -> new PostQueryRepositoryImplV1(ddbClient(), ENV_TABLE, validator()));
  }

  private static PostTxnServiceV1 txnService() {
    return cachedTxnService.get(
        () -> new PostTxnServiceImplV1(clock(), factory(), txnRepository()));
  }

  private static PostQueryServiceV1 queryService() {
    return cachedQueryService.get(() -> new PostQueryServiceImplV1(queryRepository()));
  }

  private static PostPolicies policies() {
    return cachedPolicies.get(
        () ->
            new PostPolicies(
                createPostPolicy(), getPostPolicy(),
                softDeleteOrRestorePostPolicy(), patchPostPolicy()));
  }

  private static CreatePostPolicy createPostPolicy() {
    return cachedCreatePostPolicy.get(() -> new CreatePostPolicyImplV1(postContentPolicy()));
  }

  private static GetPostPolicy getPostPolicy() {
    return cachedGetPostPolicy.get(() -> new GetPostPolicyImplV1());
  }

  private static SoftDeleteOrRestorePostPolicy softDeleteOrRestorePostPolicy() {
    return cachedSoftDeleteOrRestorePostPolicy.get(() -> new SoftDeleteOrRestorePostPolicyImplV1());
  }

  private static PatchPostPolicy patchPostPolicy() {
    return patchPostPolicy.get(() -> new PatchPostPolicyImplV1());
  }

  private static PostContentPolicy postContentPolicy() {
    return cachedPostContentPolicy.get(() -> new PostContentPolicyImplV1(profanityFilter()));
  }

  private static ProfanityFilter profanityFilter() {
    return cachedProfanityFilter.get(() -> ProfanityFilter.defaultFilter());
  }

  public static PostApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new PostApplicationServiceImplV1(
                createApplicationService(
                    UserExportWiring.useOutboundPort(), FileExportWiring.outboundPort()),
                getApplicationService(UserExportWiring.useOutboundPort()),
                softDeleteOrRestoreApplicationService(UserExportWiring.useOutboundPort()),
                patchApplicationService(
                    UserExportWiring.useOutboundPort(), FileExportWiring.outboundPort())));
  }

  private static CreatePostApplicationServiceV1 createApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort, FileOutboundPortV1 fileOutboundPort) {
    return cachedCreateApplicationService.get(
        () ->
            new CreatePostApplicationServiceImplV1(
                txnService(), policies(), userQueryOutboundPort, fileOutboundPort));
  }

  private static GetPostApplicationServiceV1 getApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedGetApplicationService.get(
        () ->
            new GetPostApplicationServiceImplV1(queryService(), policies(), userQueryOutboundPort));
  }

  private static SoftDeleteOrRestorePostApplicationServiceV1 softDeleteOrRestoreApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    return cachedSoftDeleteOrRestoreApplicationService.get(
        () ->
            new SoftDeleteOrRestorePostApplicationServiceImplV1(
                queryService(), txnService(), policies(), userQueryOutboundPort));
  }

  private static PatchPostApplicationServiceV1 patchApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort, FileOutboundPortV1 fileOutboundPort) {
    return cachedPatchApplicationService.get(
        () ->
            new PatchPostApplicationServiceImplV1(
                queryService(), txnService(), policies(), userQueryOutboundPort, fileOutboundPort));
  }
}
