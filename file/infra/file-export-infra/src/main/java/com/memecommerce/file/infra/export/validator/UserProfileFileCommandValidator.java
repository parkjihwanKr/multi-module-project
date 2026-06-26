package com.memecommerce.file.infra.export.validator;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import java.util.List;

public class UserProfileFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public UserProfileFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public String validateReplace(ReplaceUserFileCommand command) {
    support.requireNotNull("ReplaceUserFileCommand", command);

    support.requireNonBlank("sub", command.getSub());
    String pubId = support.requireNonBlank("pubId", command.getPubId());
    support.requireNonBlank("ownerNickname", command.getOwnerNickname());

    return requiredProfileImagePrefix(pubId);
  }

  public void validateProfileFiles(List<UploadFile> profileFiles, String requiredPrefix) {
    if (profileFiles == null || profileFiles.isEmpty()) {
      return;
    }

    String prefix = support.requireNonBlank("requiredPrefix", requiredPrefix);

    for (UploadFile file : profileFiles) {
      validateProfileFile(file, prefix);
    }
  }

  public void validateProfileFile(UploadFile file, String requiredPrefix) {
    support.requireNotNull("UploadFile", file);

    support.validateFileKeyPrefix(
        "profile-image",
        support.requireNonBlank("requiredPrefix", requiredPrefix),
        file.getKey());
  }

  public String requiredProfileImagePrefix(String pubId) {
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.PROFILE_IMAGE, null);
    return keyStrategy.prefixFor(support.requireNonBlank("pubId", pubId));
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