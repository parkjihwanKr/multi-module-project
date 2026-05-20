package com.memecommerce.file.port.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import java.util.List;
import java.util.Optional;

public interface FileQueryRepositoryV1 {
  List<UploadFile> listByUserAndType(String userSub, String fileType);
  List<UploadFile> findAllByPkAndSk(List<String> pkList, List<String> skList);
  List<UploadFile> findAllByUserAndKeys(String sub, List<String> cleaned);
  Optional<UploadFile> getByPubId(String pubId);
}
