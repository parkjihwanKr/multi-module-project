package com.memecommerce.file.infra.export.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.validator.UserProfileFileCommandValidator;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserProfileFileService {

  private final UserProfileFileCommandValidator validator;
  private final FileDdbOutboundAdapterImplV1 adapter;

  public List<FileSnapshot> replaceUserFile(ReplaceUserFileCommand command) {
    String requiredPrefix = validator.validateReplace(command);

    String sub = command.getSub().trim();
    String ownerNickname = command.getOwnerNickname().trim();

    List<UploadFile> profileFiles = adapter.listByUserAndType(sub, FileConstant.PROFILE_IMAGE);

    if (profileFiles == null || profileFiles.isEmpty()) {
      return List.of();
    }

    validator.validateProfileFiles(profileFiles, requiredPrefix);

    List<UploadFile> updatedFiles =
        profileFiles.stream()
            .map(file -> file.toBuilder().nickname(ownerNickname).build())
            .toList();

    adapter.putAll(updatedFiles);

    return FileSnapshot.ofList(
        updatedFiles,
        file ->
            FileSnapshot.of(
                file.getFileId(),
                file.getBucket(),
                file.getKey(),
                file.getContentType(),
                file.getCreatedAt(),
                file.getSize()));
  }
}
