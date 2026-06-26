package com.memecommerce.file.infra.export.validator;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class RoleProofFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public RoleProofFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public List<String> validateReplace(ReplaceRoleProofFilesCommand command) {
    support.requireNotNull("ReplaceRoleProofFilesCommand", command);

    support.requireNonBlank("sub", command.getSub());
    String pubId = support.requireNonBlank("pubId", command.getPubId());
    support.requireNonBlank("ownerNickname", command.getOwnerNickname());

    List<String> newKeys = normalizeRoleProofKeys(command.getS3ObjectMetas());

    if (newKeys.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "role-doc fileKeys가 비어있습니다.");
    }

    validateRoleProofKeyPrefix(pubId, newKeys);

    return newKeys;
  }

  public List<String> normalizeRoleProofKeys(List<S3ObjectMeta> s3ObjectMetas) {
    if (s3ObjectMetas == null || s3ObjectMetas.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "role-doc fileKeys가 비어있습니다.");
    }

    List<String> normalized = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();

    for (S3ObjectMeta meta : s3ObjectMetas) {
      if (meta == null) {
        continue;
      }

      String key = support.trimToNull(meta.getKey());
      if (key == null) {
        continue;
      }

      if (!seen.add(key)) {
        continue;
      }

      normalized.add(key);
    }

    return List.copyOf(normalized);
  }

  private void validateRoleProofKeyPrefix(String pubId, List<String> keys) {
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.ROLE_DOC, null);
    String requiredPrefix = keyStrategy.prefixFor(support.requireNonBlank("pubId", pubId));

    for (String key : keys) {
      support.validateFileKeyPrefix("role-doc", requiredPrefix, key);
    }
  }

  private static FileCommandValidatorSupport requireSupport(FileCommandValidatorSupport support) {
    if (support == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          "FileCommandValidatorSupport는 필수입니다.");
    }

    return support;
  }
}