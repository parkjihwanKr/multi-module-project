package com.memecommerce.meme.infra.mapper;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.infra.constants.MemeDdbConstants;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateMemeItemMapper {

  private CreateMemeItemMapper() {}

  public static Map<String, AttributeValue> toItem(Meme meme) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(MemeDdbConstants.ATTR_ID, AttributeValue.builder().s(meme.getId()).build());

    if (meme.getVer() != null) {
      item.put(
          MemeDdbConstants.ATTR_VER,
          AttributeValue.builder().n(String.valueOf(meme.getVer())).build());
    }

    item.put(MemeDdbConstants.ATTR_NAME, AttributeValue.builder().s(meme.getName()).build());
    item.put(
        MemeDdbConstants.ATTR_DESCRIPTION,
        AttributeValue.builder().s(meme.getDescription()).build());
    item.put(
        MemeDdbConstants.ATTR_HIGHLIGHT,
        AttributeValue.builder().bool(meme.getHighlight()).build());

    if (meme.getStatus() != null) {
      item.put(
          MemeDdbConstants.ATTR_STATUS,
          AttributeValue.builder().s(meme.getStatus().name()).build());
    }

    if (meme.getAllowDerivative() != null) {
      item.put(
          MemeDdbConstants.ATTR_ALLOW_DERIVATIVE,
          AttributeValue.builder().bool(meme.getAllowDerivative()).build());
    }

    if (meme.getAllowCommercialUse() != null) {
      item.put(
          MemeDdbConstants.ATTR_ALLOW_COMMERCIAL_USE,
          AttributeValue.builder().bool(meme.getAllowCommercialUse()).build());
    }

    if (meme.getCreatedAt() != null) {
      item.put(
          MemeDdbConstants.ATTR_CREATED_AT,
          AttributeValue.builder().n(String.valueOf(meme.getCreatedAt().toEpochMilli())).build());
    }

    if (meme.getUpdatedAt() != null) {
      item.put(
          MemeDdbConstants.ATTR_UPDATED_AT,
          AttributeValue.builder().n(String.valueOf(meme.getUpdatedAt().toEpochMilli())).build());
    }

    if (meme.getIsDeleted() != null) {
      item.put(
          MemeDdbConstants.ATTR_IS_DELETED,
          AttributeValue.builder().bool(meme.getIsDeleted()).build());
    }

    if (meme.getDeletedAt() != null) {
      item.put(
          MemeDdbConstants.ATTR_DELETED_AT,
          AttributeValue.builder().n(String.valueOf(meme.getDeletedAt().toEpochMilli())).build());
    }

    return item;
  }
}