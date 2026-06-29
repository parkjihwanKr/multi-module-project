package com.memecommerce.user.wiring;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.service.RoleProofFileService;
import com.memecommerce.file.infra.export.service.UserProfileFileService;
import com.memecommerce.file.infra.export.validator.FileCommandValidatorSupport;
import com.memecommerce.file.infra.export.validator.FileOutboundAdapterValidator;
import com.memecommerce.file.infra.export.validator.RoleProofFileCommandValidator;
import com.memecommerce.file.infra.export.validator.UserProfileFileCommandValidator;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.wiring.file.UserFileOutboundPort;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;

public final class UserWiring {
  private UserWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile UserFactory cachedFactory;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserValidator cachedValidator;
  private static volatile UserServiceV1 cachedService;
  private static volatile UserQueryRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile SdkHttpClient cachedAwsHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile S3Client cachedS3Client;
  private static volatile PatchUserPolicyV1 cachedPatchUserPolicy;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static volatile FileOutboundPortV1 cachedFileOutboundPort;
  private static volatile FileFactory cachedFileFactory;
  private static volatile FileDdbOutboundAdapterImplV1 cachedFileDdbOutboundAdapter;
  private static volatile ObjectStoragePort cachedObjectStorage;
  private static volatile FileCommandValidatorSupport cachedFileCommandValidatorSupport;
  private static volatile FileOutboundAdapterValidator cachedFileOutboundAdapterValidator;
  private static volatile RoleProofFileCommandValidator cachedRoleProofFileCommandValidator;
  private static volatile UserProfileFileCommandValidator cachedUserProfileFileCommandValidator;
  private static volatile RoleProofFileService cachedRoleProofFileService;
  private static volatile UserProfileFileService cachedUserProfileFileService;
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final String FILE_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_TABLE_NAME")).orElse("memeowhub-files");
  private static final String PRIVATE_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME")).orElse("memeowhub-private-bucket");
  private static final Region REGION =
      Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(REGION)
                .httpClient(awsHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static S3Client s3Client() {
    S3Client local = cachedS3Client;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedS3Client == null) {
        cachedS3Client =
            S3Client.builder()
                .region(REGION)
                .httpClient(awsHttpClient())
                .overrideConfiguration(s3Overrides())
                .build();
      }
      return cachedS3Client;
    }
  }

  private static SdkHttpClient awsHttpClient() {
    SdkHttpClient local = cachedAwsHttpClient;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAwsHttpClient == null) {
        cachedAwsHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(400))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedAwsHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static ClientOverrideConfiguration s3Overrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofSeconds(3))
        .apiCallTimeout(Duration.ofSeconds(10))
        .retryPolicy(RetryPolicy.defaultRetryPolicy())
        .build();
  }

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PubIdGenerator pubIdGenerator(){
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  public static UserFactory factory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(pubIdGenerator());
      }
      return cachedFactory;
    }
  }

  public static UserValidator validator() {
    UserValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserValidator();
      }
      return cachedValidator;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(
            clock(), factory(), queryRepo(), atomicRepo());
      }
      return cachedService;
    }
  }

  public static PatchUserPolicyV1 patchUserPolicy() {
    PatchUserPolicyV1 local = cachedPatchUserPolicy;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPatchUserPolicy == null) {
        cachedPatchUserPolicy = new PatchUserPolicyImplV1();
      }
      return cachedPatchUserPolicy;
    }
  }

  public static UserQueryRepositoryV1 queryRepo() {
    UserQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new UserQueryRepositoryImplV1(
            ddbClient(), ENV_TABLE, validator());
      }
      return cachedCrudRepo;
    }
  }

  public static UserAtomicRepositoryV1 atomicRepo() {
    UserAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo = new UserAtomicRepositoryImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedAtomicRepo;
    }
  }

  public static UserApplicationServiceV1 applicationService(
      FileOutboundPortV1 fileOutboundPort) {
    UserApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService
            = new UserApplicationServiceImplV1(userService(), fileOutboundPort, patchUserPolicy());
      }
      return cachedApplicationService;
    }
  }

  public static UserApplicationServiceV1 applicationService() {
    return applicationService(fileOutboundPort());
  }

  private static FileOutboundPortV1 fileOutboundPort() {
    FileOutboundPortV1 local = cachedFileOutboundPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFileOutboundPort == null) {
        cachedFileOutboundPort =
            new UserFileOutboundPort(roleProofFileService(), userProfileFileService());
      }
      return cachedFileOutboundPort;
    }
  }

  private static FileFactory fileFactory() {
    FileFactory local = cachedFileFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFileFactory == null) {
        cachedFileFactory = new FileFactory();
      }
      return cachedFileFactory;
    }
  }

  private static ObjectStoragePort objectStorage() {
    ObjectStoragePort local = cachedObjectStorage;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedObjectStorage == null) {
        cachedObjectStorage = new S3ObjectStorage(s3Client());
      }
      return cachedObjectStorage;
    }
  }

  private static FileDdbOutboundAdapterImplV1 fileDdbOutboundAdapter() {
    FileDdbOutboundAdapterImplV1 local = cachedFileDdbOutboundAdapter;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFileDdbOutboundAdapter == null) {
        cachedFileDdbOutboundAdapter =
            new FileDdbOutboundAdapterImplV1(
                ddbClient(), FILE_TABLE_NAME, fileOutboundAdapterValidator());
      }
      return cachedFileDdbOutboundAdapter;
    }
  }

  private static FileCommandValidatorSupport fileCommandValidatorSupport() {
    FileCommandValidatorSupport local = cachedFileCommandValidatorSupport;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFileCommandValidatorSupport == null) {
        cachedFileCommandValidatorSupport = new FileCommandValidatorSupport();
      }
      return cachedFileCommandValidatorSupport;
    }
  }

  private static FileOutboundAdapterValidator fileOutboundAdapterValidator() {
    FileOutboundAdapterValidator local = cachedFileOutboundAdapterValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFileOutboundAdapterValidator == null) {
        cachedFileOutboundAdapterValidator = new FileOutboundAdapterValidator();
      }
      return cachedFileOutboundAdapterValidator;
    }
  }

  private static RoleProofFileCommandValidator roleProofFileCommandValidator() {
    RoleProofFileCommandValidator local = cachedRoleProofFileCommandValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedRoleProofFileCommandValidator == null) {
        cachedRoleProofFileCommandValidator =
            new RoleProofFileCommandValidator(fileCommandValidatorSupport());
      }
      return cachedRoleProofFileCommandValidator;
    }
  }

  private static UserProfileFileCommandValidator userProfileFileCommandValidator() {
    UserProfileFileCommandValidator local = cachedUserProfileFileCommandValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedUserProfileFileCommandValidator == null) {
        cachedUserProfileFileCommandValidator =
            new UserProfileFileCommandValidator(fileCommandValidatorSupport());
      }
      return cachedUserProfileFileCommandValidator;
    }
  }

  private static RoleProofFileService roleProofFileService() {
    RoleProofFileService local = cachedRoleProofFileService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedRoleProofFileService == null) {
        cachedRoleProofFileService =
            new RoleProofFileService(
                roleProofFileCommandValidator(),
                clock(),
                fileFactory(),
                fileDdbOutboundAdapter(),
                objectStorage(),
                PRIVATE_BUCKET_NAME);
      }
      return cachedRoleProofFileService;
    }
  }

  private static UserProfileFileService userProfileFileService() {
    UserProfileFileService local = cachedUserProfileFileService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedUserProfileFileService == null) {
        cachedUserProfileFileService =
            new UserProfileFileService(
                userProfileFileCommandValidator(), fileDdbOutboundAdapter());
      }
      return cachedUserProfileFileService;
    }
  }
}
