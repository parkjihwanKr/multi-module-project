package com.memecommerce.file.domain.service;

import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileServiceImplV1 implements FileServiceV1{

  private final FileRepositoryV1 fileRepository;
  @Override
  public void replaceRoleProof(
      String sub, List<String> fileKeyList, String ownerNickname){
    if (sub == null || sub.isBlank())
      throw new IllegalArgumentException("sub is required");
    if (fileKeyList == null || fileKeyList.isEmpty())
      throw new IllegalArgumentException("1~3 fileKeys required");
    if(fileKeyList.size() > 3)
      throw new IllegalArgumentException("fileKey is greater than 3");

    // 중복 제거, 빈 문자열 제거
    var cleaned= fileKeyList.stream()
        .filter(k -> k != null && !k.isBlank())
        .distinct().toList();
    if (cleaned.isEmpty()) throw new IllegalArgumentException("empty fileKeys");
    fileRepository.createOneByUserRole(sub, cleaned);
  }
}
