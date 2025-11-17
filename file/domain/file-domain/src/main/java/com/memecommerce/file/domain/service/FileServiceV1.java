package com.memecommerce.file.domain.service;

import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;

public interface FileServiceV1 {
  void replaceRoleProof(
      String userSub, List<String> fileKeys, String ownerNickname);
  List<StoredFileRef> createProductCert(
      List<FileMeta> fileMetaList, String userSub,
      String type, String ownerNickname);
  List<StoredFileRef> createProductImage(
      List<FileMeta> fileMetaList, String userSub,
      String ownerNickname);
  void deleteProductFiles(
      String sub, List<String> pkList, List<String> skList);
}
