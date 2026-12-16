package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.validator.RoleProofFileCommandValidator;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.user.PatchRoleProofFilesOwnerNicknameCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RoleProofFileService {

  private final RoleProofFileCommandValidator validator;
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileDdbOutboundAdapterImplV1 adapter;
  private final ObjectStoragePort objectStorage;
  private final String privateBucket;

  public List<FileSnapshot> replaceRoleProofFiles(ReplaceRoleProofFilesCommand command) {
    List<String> newKeys = validator.validateReplace(command);

    final String sub = command.getSub().trim();
    final String pubId = command.getPubId().trim();
    final String ownerNickname = command.getOwnerNickname().trim();

    List<UploadFile> oldFileList = adapter.listByUserAndType(sub, FileConstant.ROLE_DOC);

    List<String> oldKeys =
        oldFileList == null
            ? List.of()
            : oldFileList.stream()
                .map(UploadFile::getKey)
                .filter(key -> key != null && !key.isBlank())
                .distinct()
                .toList();

    List<String> oldIds =
        oldFileList == null
            ? List.of()
            : oldFileList.stream()
                .map(UploadFile::getFileId)
                .filter(fileId -> fileId != null && !fileId.isBlank())
                .distinct()
                .toList();

    Instant now = Instant.now(clock);
    List<UploadFile> newItems = new ArrayList<>(newKeys.size());

    for (String key : newKeys) {
      String fileId = buildFileId(FileConstant.ROLE_DOC, now, UUID.randomUUID());

      newItems.add(fileFactory.fromRoleProof(sub, pubId, key, ownerNickname, now));
    }

    try {
      adapter.putAll(newItems);
    } catch (Exception e) {
      try {
        objectStorage.deleteAllBatch(privateBucket, newKeys);
      } catch (Exception ignore) {
      }

      throw e;
    }

    if (!oldKeys.isEmpty()) {
      objectStorage.deleteAll(privateBucket, oldKeys);
    }

    if (!oldIds.isEmpty()) {
      adapter.deleteAll(sub, oldIds);
    }

    return FileSnapshot.ofList(
        newItems,
        file ->
            FileSnapshot.of(
                file.getFileId(),
                file.getBucket(),
                file.getKey(),
                file.getContentType(),
                file.getCreatedAt(),
                file.getSize()));
  }

  public void patchOwnerNickname(PatchRoleProofFilesOwnerNicknameCommand command) {
    if (command == null) {
      throw FileCustomException.invalidArgument("command is required");
    }

    List<UploadFile> roleProofFiles =
        adapter.listByUserAndType(command.getSub().trim(), FileConstant.ROLE_DOC);
    if (roleProofFiles == null || roleProofFiles.isEmpty()) {
      return;
    }

    adapter.putAll(
        roleProofFiles.stream()
            .map(file -> file.toBuilder().nickname(command.getOwnerNickname().trim()).build())
            .toList());
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
