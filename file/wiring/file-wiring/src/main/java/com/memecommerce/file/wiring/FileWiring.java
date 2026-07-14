package com.memecommerce.file.wiring;

import com.memecommerce.file.app.FileApplicationServiceImplV1;
import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.infra.s3.service.PresignServiceImplV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.platform.aws.s3.S3Presigners;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.Optional;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class FileWiring {
  private FileWiring() {}

  private static final String ENV_SSE =
      Optional.ofNullable(System.getenv("ROLE_FILES_SSE"))
          .orElse("AES256");
  private static final String PRIVATE_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME"))
          .orElse("memeowhub-private-bucket");
  private static final String PUBLIC_BUCKET_NAME =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME"))
          .orElse("memeowhub-public-bucket");

  private static S3Presigner presigner() { return S3Presigners.presigner(); }
  private static volatile PresignServiceV1 cachedPresignService;
  private static volatile FileApplicationServiceV1 cachedApplicationService;

  public static PresignServiceV1 presignService() {
    PresignServiceV1 local = cachedPresignService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedPresignService != null) return cachedPresignService;
      cachedPresignService = new PresignServiceImplV1(
          presigner(),
          ENV_SSE,
          PRIVATE_BUCKET_NAME,
          PUBLIC_BUCKET_NAME);
      return cachedPresignService;
    }
  }

  public static FileApplicationServiceV1 fileApplicationService(
      UserQueryOutboundPortV1 userOutboundPort
  ) {
    FileApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (FileWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new FileApplicationServiceImplV1(
          userOutboundPort,
          presignService());
      return cachedApplicationService;
    }
  }
}
