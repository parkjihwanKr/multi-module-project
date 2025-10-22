package com.memecommerce.file.domain.service;

import java.util.List;

public interface FileServiceV1 {
  void replaceRoleProof(
      String userSub, List<String> fileKeys, String ownerNickname);
}
