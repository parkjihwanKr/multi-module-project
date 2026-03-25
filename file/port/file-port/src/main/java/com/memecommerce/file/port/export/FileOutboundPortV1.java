package com.memecommerce.file.port.export;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.model.ProductFileCleanupHandle;
import com.memecommerce.file.port.usecase.query.CreateMemeImageQuery;
import com.memecommerce.file.port.usecase.command.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.List;

public interface FileOutboundPortV1 {
  List<FileSnapshot> replaceRoleProof(
      String sub, List<S3ObjectMeta> s3ObjectMetas, String pubId, String ownerNickname);
  List<StoredFileRef> createProductCert(
      List<S3ObjectMeta> fileMetaList, String userSub,
      String type, String ownerNickname);
  List<StoredFileRef> createProductImage(
      List<S3ObjectMeta> fileMetaList, String userSub,
      String ownerNickname);
  ProductFileCleanupHandle createProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname);
  void deleteProductFiles(String sub, List<String> pkList, List<String> skList);
  void enqueueCleanupForProductCreateFailed(ProductFileCleanupHandle cleanupHandle);
  void deleteProductFilesByKeys(String userSub, List<String> fileKeyList);
  ProductFileCleanupHandle deleteAndCreateProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname);
  List<FileSnapshot> createMemeImageList(CreateMemeImageQuery query);
  List<FileSnapshot> createEmotionImage(CreateEmojiFileCommand request);
}
