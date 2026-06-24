package com.memecommerce.notification.infra.validator;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;

public class NotificationValidator {
  public void validateCreate(Notification notification) {
    requireNonNull("notification", notification);
    requireNonBlank(NotificationDdbConstants.FIELD_ID, notification.getId());
    requireNonBlank(NotificationDdbConstants.FIELD_TARGET_KEY, notification.getTargetKey());
    requireNonBlank(NotificationDdbConstants.FIELD_TITLE, notification.getTitle());
    requireNonBlank(NotificationDdbConstants.FIELD_MESSAGE, notification.getMessage());
    requireNonNull(NotificationDdbConstants.FIELD_CREATED_AT, notification.getCreatedAt());
    requireNonNull(NotificationDdbConstants.FIELD_UPDATED_AT, notification.getUpdatedAt());
    requireNonNull(NotificationDdbConstants.FIELD_VER, notification.getVer());
    requireNonNull(NotificationDdbConstants.FIELD_STATUS, notification.getStatus());
    requireNonNull(NotificationDdbConstants.FIELD_AUDIENCE_TYPE, notification.getAudienceType());
    requireNonNull(NotificationDdbConstants.FIELD_CHANNEL, notification.getChannel());
    requirePositive(NotificationDdbConstants.FIELD_VER, notification.getVer());
  }

  public void requireId(String id){
    if (id == null || id.isBlank())
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, id);
  }

  private void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, fieldName);
  }

  private void requireNonNull(String fieldName, Object value) {
    if (value == null)
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, fieldName);
  }

  private void requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0L)
      throw new NotificationCustomException(NotificationExceptionCode.MUST_BE_POSITIVE, fieldName);
  }
}
