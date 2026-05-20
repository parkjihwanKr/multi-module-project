package com.memecommerce.file.infra.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.usecase.command.user.ReplaceUserFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserProfileFileService {

  private final FileQueryRepositoryV1 fileQueryRepository;
  private final FileTxnRepositoryV1 fileTxnRepository;

  public List<FileSnapshot> replaceUserFile(ReplaceUserFileCommand command) {
    // 1) profile key 기준 확인
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.PROFILE_IMAGE, null);
    String requiredPrefix = keyStrategy.prefixFor(command.getPubId());

    // 2) 기존 profile 메타 조회
    List<UploadFile> profileFiles =
        fileQueryRepository.listByUserAndType(command.getSub(), FileConstant.PROFILE_IMAGE);
    if (profileFiles == null || profileFiles.isEmpty()) {
      return List.of();
    }

    // 3) key는 pubId 기반이므로 이동하지 않고 메타 닉네임만 동기화
    List<UploadFile> updatedFiles =
        profileFiles.stream()
            .peek(file -> validateProfileKey(file, requiredPrefix))
            .map(file -> file.toBuilder().nickname(command.getOwnerNickname()).build())
            .toList();

    // 4) 메타 저장
    fileTxnRepository.putAll(updatedFiles);

    // 5) 스냅샷 반환
    return FileSnapshot.ofList(updatedFiles);
  }

  private void validateProfileKey(UploadFile file, String requiredPrefix) {
    String key = file.getKey();
    FileAssert.require(
        key != null && key.startsWith(requiredPrefix),
        "profile-image key prefix가 올바르지 않습니다. requiredPrefix="
            + requiredPrefix
            + ", key="
            + key);
  }
}
