package com.memecommerce.file.wiring;

import com.memecommerce.settlement.wiring.SettlementWiring;
import com.memecommerce.file.app.FileApplicationServiceImplV1;
import com.memecommerce.file.app.converter.FileUploadWorkflowPayloadConverter;
import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.s3.service.PresignServiceImplV1;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.s3.S3Presigners;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Optional;

public final class FileWiring {
  private FileWiring() {}

  private static final String ENV_SSE =
      Optional.ofNullable(System.getenv("ROLE_FILES_SSE")).orElse("AES256");
  private static final String PRIVATE_BUCKET =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME")).orElse("memeowhub-private-bucket");
  private static final String PUBLIC_BUCKET =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME")).orElse("memeowhub-public-bucket");
  private static final String FILE_OUTBOX_TABLE_NAME =
      Optional.ofNullable(System.getenv("FILE_OUTBOX_TABLE_NAME")).orElse("memeowhub-file-outbox");

  public static FileApplicationServiceV1 fileApplicationService() {
    return UploadsPresignGraph.APPLICATION_SERVICE;
  }

  /** uploads-presign Lambda가 필요한 객체만 한 번 조립한다. */
  private static final class UploadsPresignGraph {
    private static final PresignServiceV1 PRESIGN_SERVICE =
        new PresignServiceImplV1(
            S3Presigners.presigner(), ENV_SSE, PRIVATE_BUCKET, PUBLIC_BUCKET);
    private static final FileUploadWorkflowPortV1 FILE_OUTBOX_PORT =
        new FileOutboxRepositoryImplV1(AwsDdbClients.ddbClient(), FILE_OUTBOX_TABLE_NAME);
    private static final FileApplicationServiceV1 APPLICATION_SERVICE =
        new FileApplicationServiceImplV1(
            PRESIGN_SERVICE,
            FILE_OUTBOX_PORT,
            new FileUploadWorkflowPayloadConverter(JsonMapperFactory.defaultMapper()),
            SettlementWiring.consentOutboundPort());
  }
}
