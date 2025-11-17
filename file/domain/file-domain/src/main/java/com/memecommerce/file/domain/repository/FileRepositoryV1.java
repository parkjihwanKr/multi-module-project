package com.memecommerce.file.domain.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;

public interface FileRepositoryV1 {
  List<UploadFile> listByUserAndType(String userSub, String fileType);
  void putAll(List<UploadFile> newItems);
  void deleteAll(String sub, List<String> oldIds);
  List<UploadFile> findAllByPkAndSk(List<String> pkList, List<String> skList);
  void deleteAllByPkAndPk(List<String> pkList, List<String> skList);
}
