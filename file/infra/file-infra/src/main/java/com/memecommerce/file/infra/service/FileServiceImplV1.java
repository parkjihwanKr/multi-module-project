package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.service.FileServiceV1;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileServiceImplV1 implements FileServiceV1 {
  private final Clock clock;
  private final FileQueryRepositoryV1 fileQueryRepository;
  private final FileTxnRepositoryV1 fileTxnRepository;
  private final ObjectStoragePort objectStorage;
  private final String bucket;

  @Override
  public void deleteProductFiles(
      String sub, List<String> pkList, List<String> skList) {
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.require(
        pkList.size() == skList.size(),
        "요청하신 pk, sk의 개수가 맞지 않습니다.");
    FileAssert.require(
        !pkList.isEmpty() && !skList.isEmpty(),
        "요청하신 pk, sk가 없습니다");

    List<String> productFilesKeyList =
        fileQueryRepository.findAllByPkAndSk(pkList, skList).stream()
            .map(UploadFile::getKey)
            .toList();

    objectStorage.deleteAllBatch(bucket, productFilesKeyList);
    fileTxnRepository.deleteAllByPkAndSk(pkList, skList);
  }
}
