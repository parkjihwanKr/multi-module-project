package com.memecommerce.comment.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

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
import com.memecommerce.comment.infra.repository.CommentQueryRepositoryImplV1;
import com.memecommerce.comment.infra.repository.CatalogCommentRepositoryImplV1;
import com.memecommerce.comment.infra.repository.CommentTxnRepositoryImplV1;
import com.memecommerce.comment.infra.service.CommentQueryServiceImplV1;
import com.memecommerce.comment.infra.service.CatalogCommentServiceImplV1;
import com.memecommerce.comment.infra.service.CommentTxnServiceImplV1;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.service.CatalogCommentServiceV1;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.repository.CommentQueryRepositoryV1;
import com.memecommerce.comment.port.repository.CommentTxnRepositoryV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.service.CommentTxnServiceV1;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.post.wiring.export.PostExportWiring;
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

public final class CommentWiring {
  private CommentWiring(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("COMMENT_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-comments");

  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentFactory> cachedFactory =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentValidator> cachedValidator =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentTxnRepositoryV1> cachedTxnRepository =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentTxnServiceV1> cachedTxnService =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentQueryServiceV1> cachedQueryService =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<ProfanityFilter> cachedProfanityFilter =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentContentPolicy> cachedCommentContentPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CreateCommentPolicy> cachedCreateCommentPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CreateReplyPolicy> cachedCreateReplyPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<SoftDeleteCommentPolicy> cachedSoftDeleteCommentPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<SoftDeleteReplyPolicy> cachedSoftDeleteReplyPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<PatchCommentPolicy> cachedPatchCommentPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<PatchReplyPolicy> cachedPatchReplyPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<GetCommentPagePolicy> cachedGetCommentPagePolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<GetReplyPagePolicy> cachedGetReplyPagePolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<HardDeletePolicy> cachedHardDeletePolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<HardDeleteReplyPolicy> cachedHardDeleteReplyPolicy =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentPolicies> cachedPolicies =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CommentApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<ReplyApplicationServiceV1> cachedReplyApplicationService =
      new LazyWiring<>(CommentWiring.class);
  private static final LazyWiring<CatalogCommentServiceV1> cachedCatalogCommentService =
      new LazyWiring<>(CommentWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static CommentFactory factory() {
    return cachedFactory.get(() -> new CommentFactory());
  }

  private static CommentValidator validator() {
    return cachedValidator.get(() -> new CommentValidator());
  }

  private static CommentTxnRepositoryV1 txnRepository(DynamoDbClient dynamoDbClient) {
    return cachedTxnRepository.get(
        () -> new CommentTxnRepositoryImplV1(ddbClient(), ENV_TABLE, validator()));
  }

  private static CommentQueryRepositoryV1 queryRepository(DynamoDbClient dynamoDbClient) {
    return cachedQueryRepository.get(
        () -> new CommentQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static CommentTxnServiceV1 txnService(DynamoDbClient dynamoDbClient) {
    return cachedTxnService.get(
        () -> new CommentTxnServiceImplV1(clock(), factory(), txnRepository(dynamoDbClient)));
  }

  private static CommentQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    return cachedQueryService.get(
        () -> new CommentQueryServiceImplV1(queryRepository(dynamoDbClient)));
  }

  private static CommentContentPolicy commentContentPolicy() {
    return cachedCommentContentPolicy.get(() -> new CommentContentPolicyImplV1(profanityFilter()));
  }

  private static CreateCommentPolicy createCommentPolicy() {
    return cachedCreateCommentPolicy.get(
        () -> new CreateCommentPolicyImplV1(commentContentPolicy()));
  }

  private static CreateReplyPolicy createReplyPolicy() {
    return cachedCreateReplyPolicy.get(() -> new CreateReplyPolicyImplV1(commentContentPolicy()));
  }

  private static SoftDeleteCommentPolicy softDeleteCommentPolicy() {
    return cachedSoftDeleteCommentPolicy.get(() -> new SoftDeleteCommentPolicyImplV1());
  }

  private static SoftDeleteReplyPolicy softDeleteReplyPolicy() {
    return cachedSoftDeleteReplyPolicy.get(() -> new SoftDeleteReplyPolicyImplV1());
  }

  private static PatchCommentPolicy patchCommentPolicy() {
    return cachedPatchCommentPolicy.get(() -> new PatchCommentPolicyImplV1(commentContentPolicy()));
  }

  private static PatchReplyPolicy patchReplyPolicy() {
    return cachedPatchReplyPolicy.get(() -> new PatchReplyPolicyImplV1(commentContentPolicy()));
  }

  private static GetCommentPagePolicy getCommentPagePolicy() {
    return cachedGetCommentPagePolicy.get(() -> new GetCommentPagePolicyImplV1());
  }

  private static GetReplyPagePolicy getReplyPagePolicy() {
    return cachedGetReplyPagePolicy.get(() -> new GetReplyPagePolicyImplV1());
  }

  private static HardDeletePolicy hardDeletePolicy() {
    return cachedHardDeletePolicy.get(() -> new HardDeletePolicyImplV1());
  }

  private static HardDeleteReplyPolicy hardDeleteReplyPolicy() {
    return cachedHardDeleteReplyPolicy.get(() -> new HardDeleteReplyPolicyImplV1());
  }

  private static CommentPolicies policies() {
    return cachedPolicies.get(
        () ->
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
                hardDeleteReplyPolicy()));
  }

  private static ProfanityFilter profanityFilter() {
    return cachedProfanityFilter.get(() -> ProfanityFilter.defaultFilter());
  }

  public static CommentApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CommentApplicationServiceImplV1(
              PostExportWiring.queryOutboundPort(dynamoDbClient),
              PostExportWiring.commandOutboundPort(dynamoDbClient),
              txnService(dynamoDbClient),
              queryService(dynamoDbClient),
              policies(),
              UserExportWiring.useOutboundPort(dynamoDbClient));
        });
  }

  public static CatalogCommentServiceV1 catalogCommentService() {
    return cachedCatalogCommentService.get(
        () -> {
          DynamoDbClient ddb = ddbClient();
          String catalogTable =
              Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE"))
                  .orElse("memeowhub-commerce-catalog-dev");
          return new CatalogCommentServiceImplV1(
              new CatalogCommentRepositoryImplV1(
                  ddb, ENV_TABLE, catalogTable, clock(), validator()),
              factory(),
              profanityFilter(),
              clock());
        });
  }

  public static ReplyApplicationServiceV1 replyApplicationService() {
    return cachedReplyApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ReplyApplicationServiceImplV1(
              txnService(dynamoDbClient),
              queryService(dynamoDbClient),
              policies(),
              PostExportWiring.queryOutboundPort(dynamoDbClient),
              PostExportWiring.commandOutboundPort(dynamoDbClient),
              UserExportWiring.useOutboundPort(dynamoDbClient));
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
