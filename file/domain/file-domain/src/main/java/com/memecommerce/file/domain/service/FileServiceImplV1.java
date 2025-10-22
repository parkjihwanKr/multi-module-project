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

    for (String k : cleaned) {
      if (!ownsKey(k, sub, ownerNickname))
        throw new IllegalArgumentException("invalid key ownership: " + k);
    }
    fileRepository.createOneByUserRole(sub, cleaned);
  }

  private boolean ownsKey(String key, String sub, String nickname) {
    // 필요 시 더 엄격하게 패턴 체크
    return key.startsWith("users/" + sub + "/roles/")
        || (nickname != null && key.startsWith("users/" + nickname + "/roles/"));
  }
}
