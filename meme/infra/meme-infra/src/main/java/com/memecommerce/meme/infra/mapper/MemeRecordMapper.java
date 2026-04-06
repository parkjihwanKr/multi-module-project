package com.memecommerce.meme.infra.mapper;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.infra.constants.MemeDdbConstants;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeRecordMapper {

  private MemeRecordMapper() {}

  public static Meme toMeme(Map<String, AttributeValue> item) {
    return Meme.Builder.builder()
        .id(getString(item, MemeDdbConstants.ATTR_ID))
        .ver(getLong(item, MemeDdbConstants.ATTR_VER))
        .name(getString(item, MemeDdbConstants.ATTR_NAME))
        .description(getString(item, MemeDdbConstants.ATTR_DESCRIPTION))
        .highlight(getBoolean(item, MemeDdbConstants.ATTR_HIGHLIGHT, false))
        .status(getStatus(item, MemeDdbConstants.ATTR_STATUS))
        .allowDerivative(getNullableBoolean(item, MemeDdbConstants.ATTR_ALLOW_DERIVATIVE))
        .allowCommercialUse(getNullableBoolean(item, MemeDdbConstants.ATTR_ALLOW_COMMERCIAL_USE))
        .createdAt(getInstant(item, MemeDdbConstants.ATTR_CREATED_AT))
        .updatedAt(getInstant(item, MemeDdbConstants.ATTR_UPDATED_AT))
        .isDeleted(getNullableBoolean(item, MemeDdbConstants.ATTR_IS_DELETED))
        .deletedAt(getInstant(item, MemeDdbConstants.ATTR_DELETED_AT))
        .build();
  }

  private static String getString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private static Long getLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.n() == null ? null : Long.valueOf(value.n());
  }

  private static boolean getBoolean(
      Map<String, AttributeValue> item,
      String key,
      boolean defaultValue) {

    AttributeValue value = item.get(key);
    return value == null || value.bool() == null ? defaultValue : value.bool();
  }

  private static Boolean getNullableBoolean(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.bool();
  }

  private static Instant getInstant(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.n() == null
        ? null
        : Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  private static MemeStatus getStatus(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.s() == null ? null : MemeStatus.valueOf(value.s());
  }
}