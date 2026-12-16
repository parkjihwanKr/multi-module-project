package com.memecommerce.file.infra.event.role;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class RoleProofFileEventService {
  private final RoleProofFileEventDdbAdapter adapter;
  private final S3ObjectStorage objectStorage;
  private final String privateBucket;
  private final Clock clock;
  private final FileFactory fileFactory;

  public void replace(ReplaceRoleProofFilesEventCommand command) {
    require(command != null, "role proof command is required");
    String sub = requireText(command.getSub(), "sub");
    String pubId = requireText(command.getPubId(), "pubId");
    String nickname = requireText(command.getOwnerNickname(), "ownerNickname");
    List<S3ObjectMeta> newMetas = validateMetas(pubId, command.getFileMetas());
    List<String> newKeys = newMetas.stream().map(S3ObjectMeta::getKey).toList();

    List<UploadFile> oldFiles = adapter.listByUserAndRoleDoc(sub);
    List<String> oldKeys =
        oldFiles.stream()
            .map(UploadFile::getKey)
            .filter(key -> key != null && !key.isBlank())
            .distinct()
            .toList();
    List<String> oldIds =
        oldFiles.stream()
            .map(UploadFile::getFileId)
            .filter(id -> id != null && !id.isBlank())
            .distinct()
            .toList();

    Instant now = Instant.now(clock);
    List<UploadFile> newFiles =
        newMetas.stream()
            .map(meta -> fileFactory.fromRoleProof(sub, pubId, meta, nickname, now))
            .toList();
    try {
      adapter.putAll(newFiles);
    } catch (Exception exception) {
      objectStorage.deleteAll(privateBucket, newKeys);
      throw exception;
    }

    if (!oldKeys.isEmpty()) objectStorage.deleteAll(privateBucket, oldKeys);
    if (!oldIds.isEmpty()) adapter.deleteAll(sub, oldIds);
  }

  private static List<S3ObjectMeta> validateMetas(String pubId, List<S3ObjectMeta> metas) {
    require(metas != null && !metas.isEmpty(), "role-doc fileKeys가 비어있습니다.");
    String prefix = KeyStrategy.defaultFor("role-doc", null).prefixFor(pubId);
    Set<String> keys = new LinkedHashSet<>();
    List<S3ObjectMeta> normalized = new java.util.ArrayList<>();
    for (S3ObjectMeta meta : metas) {
      if (meta == null || meta.getKey() == null || meta.getKey().isBlank()) continue;
      String key = meta.getKey().trim();
      require(key.startsWith(prefix), "role-doc key prefix가 올바르지 않습니다.");
      if (keys.add(key)) {
        normalized.add(
            S3ObjectMeta.builder()
                .key(key)
                .contentType(requireText(meta.getContentType(), "role-doc contentType"))
                .size(meta.getSize())
                .originalFilename(
                    meta.getOriginalFilename() == null || meta.getOriginalFilename().isBlank()
                        ? filenameFromKey(key)
                        : meta.getOriginalFilename().trim())
                .build());
      }
    }
    require(!keys.isEmpty(), "role-doc fileKeys가 비어있습니다.");
    return List.copyOf(normalized);
  }

  private static String filenameFromKey(String key) {
    int separator = key.lastIndexOf('/');
    return separator < 0 ? key : key.substring(separator + 1);
  }

  private static String requireText(String value, String name) {
    require(value != null && !value.isBlank(), name + " is required");
    return value.trim();
  }

  private static void require(boolean condition, String message) {
    if (!condition) throw FileCustomException.invalidArgument(message);
  }
}
