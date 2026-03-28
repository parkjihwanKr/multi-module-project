package com.memecommerce.file.port.service;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import java.util.List;

public interface FileServiceV1 {
  void replaceRoleProof(
      String userSub, List<String> fileKeys, String ownerNickname);
  List<StoredFileRef> createProductCert(
      List<S3ObjectMeta> fileMetaList, String userSub,
      String type, String ownerNickname);
  List<StoredFileRef> createProductImage(
      List<S3ObjectMeta> fileMetaList, String userSub,
      String ownerNickname);
  EnqueueProductFileCleanupCommand createProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname);
  void deleteProductFiles(String sub, List<String> pkList, List<String> skList);
  void enqueueCleanupForProductCreateFailed(EnqueueProductFileCleanupCommand cleanupHandle);
  void deleteProductFilesByKeys(String userSub, List<String> fileKeyList);
}
