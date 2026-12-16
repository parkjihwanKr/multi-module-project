package com.memecommerce.file.wiring.create;

import com.memecommerce.file.infra.create.repository.FileCommandRepositoryV1;
import com.memecommerce.file.infra.create.service.FileCommandServiceImplV1;
import com.memecommerce.file.port.create.service.FileCommandServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CreateFileWiring {
  private CreateFileWiring() {}

  private static final String FILE_TABLE =
      Optional.ofNullable(System.getenv("FILE_TABLE_NAME")).orElse("memeowhub-files");
  private static final String PRIVATE_BUCKET =
      Optional.ofNullable(System.getenv("PRIVATE_BUCKET_NAME")).orElse("memeowhub-private-assets");
  private static final String PUBLIC_BUCKET =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME")).orElse("memeowhub-public-assets");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<FileCommandServiceV1> cachedService =
      new LazyWiring<>(CreateFileWiring.class);
  private static final LazyWiring<FileCommandRepositoryV1> cachedRepository =
      new LazyWiring<>(CreateFileWiring.class);

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static FileCommandServiceV1 service() {
    return cachedService.get(
        () ->
            new FileCommandServiceImplV1(
                clock(), repository(ddbClient()), PRIVATE_BUCKET, PUBLIC_BUCKET));
  }

  private static FileCommandRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(() -> new FileCommandRepositoryV1(dynamoDbClient, FILE_TABLE));
  }
}
