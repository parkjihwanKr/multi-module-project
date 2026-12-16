package com.memecommerce.user.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.app.ArchiveUserWithdrawalApplicationServiceImplV1;
import com.memecommerce.user.app.PrepareUserWithdrawalApplicationServiceImplV1;
import com.memecommerce.user.contract.app.ArchiveUserWithdrawalApplicationServiceV1;
import com.memecommerce.user.contract.app.PrepareUserWithdrawalApplicationServiceV1;
import com.memecommerce.user.infra.repository.UserWithdrawalArchiveS3AdapterV1;
import com.memecommerce.user.infra.repository.UserWithdrawalDdbAdapterV1;
import com.memecommerce.user.infra.service.UserWithdrawalArchiveServiceImplV1;
import com.memecommerce.user.infra.service.UserWithdrawalServiceImplV1;
import java.time.Clock;
import java.util.Objects;

public final class UserWithdrawalWiring {
  private UserWithdrawalWiring() {}

  public static PrepareUserWithdrawalApplicationServiceV1 applicationService() {
    return Holder.SERVICE;
  }

  public static ArchiveUserWithdrawalApplicationServiceV1 archiveApplicationService() {
    return ArchiveHolder.SERVICE;
  }

  private static UserWithdrawalDdbAdapterV1 withdrawalAdapter() {
    return new UserWithdrawalDdbAdapterV1(
        AwsDdbClients.ddbClient(),
        Objects.requireNonNull(System.getenv("USERS_TABLE"), "USERS_TABLE"),
        Objects.requireNonNull(System.getenv("WITHDRAWAL_JOBS_TABLE"), "WITHDRAWAL_JOBS_TABLE"));
  }

  private static final class Holder {
    private static final PrepareUserWithdrawalApplicationServiceV1 SERVICE =
        new PrepareUserWithdrawalApplicationServiceImplV1(
            Clock.systemUTC(), new UserWithdrawalServiceImplV1(withdrawalAdapter()));
  }

  private static final class ArchiveHolder {
    private static final ArchiveUserWithdrawalApplicationServiceV1 SERVICE =
        new ArchiveUserWithdrawalApplicationServiceImplV1(
            Clock.systemUTC(),
            new UserWithdrawalArchiveServiceImplV1(
                withdrawalAdapter(),
                new UserWithdrawalArchiveS3AdapterV1(
                    S3Clients.s3(),
                    JsonMapperFactory.defaultMapper(),
                    Objects.requireNonNull(
                        System.getenv("WITHDRAWAL_ARCHIVE_BUCKET"),
                        "WITHDRAWAL_ARCHIVE_BUCKET"))));
  }
}
