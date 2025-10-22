package com.memecommerce.file.domain.repository;

import java.util.List;

public interface FileRepositoryV1 {
  void createOneByUserRole(
      String userSub, List<String> fileKeyList);
}
