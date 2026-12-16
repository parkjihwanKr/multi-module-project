package com.memecommerce.meme.infra.validator;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import java.time.Instant;

public final class MemeValidator {

  public void validateCreate(Meme meme) {
    validateRequired("meme", meme);

    validateRequired("id", meme.getId());
    validateRequired("name", meme.getName());
    validateRequired("description", meme.getDescription());
    validateRequired("status", meme.getStatus());
    validateRequired("createdAt", meme.getCreatedAt());
    validateRequired("updatedAt", meme.getUpdatedAt());
    validateRequired("allowDerivative", meme.getAllowDerivative());
    validateRequired("allowCommercialUse", meme.getAllowCommercialUse());
    validateRequired("isDeleted", meme.getIsDeleted());
  }

  public void validateId(String id) {
    validateRequired("id", id);
  }

  public void validateName(String name) {
    validateRequired("name", name);
  }

  public void validatePatch(String id, String name, String description, Instant now) {
    validateRequired("id", id);
    validateRequired("name", name);
    validateRequired("description", description);
    validateRequired("now", now);
  }

  public void validateSoftDelete(DeleteMemeCommand command, Instant now) {
    validateRequired("command", command);
    validateRequired("now", now);
    validateRequired("id", command.getId());

    if (!command.isFlags()) {
      throw new MemeCustomException(
          MemeExceptionCode.BAD_REQUEST_DELETE_ACTION,
          "Your request command isDeleted : false, but this action is softDelete action.");
    }
  }

  public void validateRestore(DeleteMemeCommand command, Instant now) {
    validateRequired("command", command);
    validateRequired("now", now);
    validateRequired("id", command.getId());

    if (command.isFlags()) {
      throw new MemeCustomException(
          MemeExceptionCode.BAD_REQUEST_DELETE_ACTION,
          "restore action requires isDeleted=false.");
    }
  }

  private void validateRequired(String fieldName, Object value) {
    if (value == null) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, fieldName);
    }

    if (value instanceof String str && str.isBlank()) {
      throw new MemeCustomException(MemeExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
