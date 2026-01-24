package com.memecomerce.file.wiring;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.factory.FileRepositoryFactory;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.infra.service.FileOutboundPortImplV1;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import java.time.Clock;
import software.amazon.awssdk.awscore.AwsClient;

public final class FileWiring {
  private FileWiring() {}

  private static volatile FileServiceV1 cachedService;
  private static volatile FileOutboundPortV1 cachedPort;
  private static volatile FileApplicationServiceV1 fileApplicationService;

  public static FileServiceV1 fileService() {
    return cachedService;
  }

  public static FileOutboundPortV1 useOutboundPort(){
    FileFactory fileFactory = new FileFactory(Clock.systemUTC());
    FileRepositoryV1 fileRepository = FileRepositoryFactory.fromEnv();
    ObjectStoragePort objectStoragePort = null;

    cachedPort = new FileOutboundPortImplV1(
        fileFactory, fileRepository, null, null, null);
    return cachedPort;
  }

  public static FileApplicationServiceV1 fileApplicationService() {
    return fileApplicationService;
  }

}
