package com.memecommerce.file.port.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;

public interface FileTxnRepositoryV1 {
  void putAll(List<UploadFile> newItems);
  void deleteAll(String sub, List<String> oldIds);
  void deleteAllByPkAndSk(List<String> pkList, List<String> skList);
}
