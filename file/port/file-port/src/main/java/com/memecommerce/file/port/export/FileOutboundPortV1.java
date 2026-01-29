package com.memecommerce.file.port.export;

import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.model.ProductFileCleanupHandle;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.List;

public interface FileOutboundPortV1 {
  List<FileSnapshot> replaceRoleProof(
      String userSub, List<String> fileKeys, String ownerNickname);
  List<StoredFileRef> createProductCert(
      List<FileMeta> fileMetaList, String userSub,
      String type, String ownerNickname);
  List<StoredFileRef> createProductImage(
      List<FileMeta> fileMetaList, String userSub,
      String ownerNickname);
  ProductFileCleanupHandle createProductTask(
      List<FileMeta> certificates, List<FileMeta> images, String userSub, String nickname);
  void deleteProductFiles(String sub, List<String> pkList, List<String> skList);
  void enqueueCleanupForProductCreateFailed(ProductFileCleanupHandle cleanupHandle);
  void deleteProductFilesByKeys(String userSub, List<String> fileKeyList);
  ProductFileCleanupHandle deleteAndCreateProductTask(
      List<FileMeta> certificates, List<FileMeta> images, String userSub, String nickname);
}
