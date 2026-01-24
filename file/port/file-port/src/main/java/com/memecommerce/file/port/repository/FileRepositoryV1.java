package com.memecommerce.file.port.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;

public interface FileRepositoryV1 {
  List<UploadFile> listByUserAndType(String userSub, String fileType);
  void putAll(List<UploadFile> newItems);
  void deleteAll(String sub, List<String> oldIds);
  List<UploadFile> findAllByPkAndSk(List<String> pkList, List<String> skList);
  void deleteAllByPkAndSk(List<String> pkList, List<String> skList);
  List<UploadFile> findAllByUserAndKeys(String sub, List<String> cleaned);
}
