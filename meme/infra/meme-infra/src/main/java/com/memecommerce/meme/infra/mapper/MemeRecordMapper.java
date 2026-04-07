package com.memecommerce.meme.infra.mapper;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeStatus;
import com.memecommerce.meme.infra.constants.MemeDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class MemeRecordMapper extends MemeItemMapper {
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
        .createdAt(getInstantEpochMillis(item, MemeDdbConstants.ATTR_CREATED_AT))
        .updatedAt(getInstantEpochMillis(item, MemeDdbConstants.ATTR_UPDATED_AT))
        .isDeleted(getNullableBoolean(item, MemeDdbConstants.ATTR_IS_DELETED))
        .deletedAt(getInstantEpochMillis(item, MemeDdbConstants.ATTR_DELETED_AT))
        .build();
  }

  private static MemeStatus getStatus(Map<String, AttributeValue> item, String key) {
    String value = getString(item, key);
    return value == null ? null : MemeStatus.valueOf(value);
  }
}