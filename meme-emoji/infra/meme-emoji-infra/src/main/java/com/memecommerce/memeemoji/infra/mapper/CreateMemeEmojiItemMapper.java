package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CreateMemeEmojiItemMapper extends MemeEmojiItemMapper {
  private CreateMemeEmojiItemMapper() {}

  public static Map<String, AttributeValue> toItem(MemeEmojiPack memeEmojiPack) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(MemeEmojiDdbConstants.FIELD_ID, stringAttr(memeEmojiPack.getId()));
    item.put(MemeEmojiDdbConstants.FIELD_MEME_ID, stringAttr(memeEmojiPack.getMemeId()));
    item.put(MemeEmojiDdbConstants.FIELD_EMOJI_ID, stringAttr(memeEmojiPack.getEmojiId()));
    item.put(MemeEmojiDdbConstants.FIELD_OWNER_SUB, stringAttr(memeEmojiPack.getOwnerSub()));
    item.put(MemeEmojiDdbConstants.FIELD_EMOJI_ILLUSTRATOR, stringAttr(memeEmojiPack.getEmojiIllustrator()));
    item.put(MemeEmojiDdbConstants.FIELD_NAME, stringAttr(memeEmojiPack.getName()));
    item.put(MemeEmojiDdbConstants.FIELD_DESCRIPTION, stringAttr(memeEmojiPack.getDescription()));
    item.put(MemeEmojiDdbConstants.FIELD_DETAILS, stringAttr(memeEmojiPack.getDetails()));
    item.put(
        MemeEmojiDdbConstants.FIELD_MEME_EMOJI_IMAGE_REFS,
        imageRefsAttr(memeEmojiPack.getMemeEmojiImageRefs()));
    item.put(MemeEmojiDdbConstants.FIELD_AMOUNT, decimalAttr(memeEmojiPack.getAmount()));
    item.put(MemeEmojiDdbConstants.FIELD_PRICE, decimalAttr(memeEmojiPack.getPrice()));
    item.put(MemeEmojiDdbConstants.FIELD_FEE, decimalAttr(memeEmojiPack.getFee()));
    item.put(MemeEmojiDdbConstants.FIELD_STATUS, stringAttr(memeEmojiPack.getStatus().getCode()));
    item.put(MemeEmojiDdbConstants.FIELD_IS_DELETED, boolAttr(memeEmojiPack.getIsDeleted()));
    item.put(MemeEmojiDdbConstants.FIELD_CREATED_AT, instantAttr(memeEmojiPack.getCreatedAt()));
    item.put(MemeEmojiDdbConstants.FIELD_UPDATED_AT, instantAttr(memeEmojiPack.getUpdatedAt()));
    item.put(MemeEmojiDdbConstants.FIELD_VER, numberAttr(memeEmojiPack.getVer()));
    item.put(MemeEmojiDdbConstants.FIELD_DRAFT_APPROVED_BY_ADMIN, boolAttr(memeEmojiPack.getDraftApprovedByAdmin()));
    item.put(MemeEmojiDdbConstants.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR, boolAttr(memeEmojiPack.getDraftApprovedByIllustrator()));
    item.put(MemeEmojiDdbConstants.FIELD_DRAFT_REJECTED, boolAttr(memeEmojiPack.getDraftRejected()));
    item.put(MemeEmojiDdbConstants.FIELD_FINAL_APPROVED_BY_ADMIN, boolAttr(memeEmojiPack.getFinalApprovedByAdmin()));
    item.put(MemeEmojiDdbConstants.FIELD_FINAL_APPROVED_BY_OWNER, boolAttr(memeEmojiPack.getFinalApprovedByOwner()));
    item.put(MemeEmojiDdbConstants.FIELD_FINAL_REJECTED, boolAttr(memeEmojiPack.getFinalRejected()));

    item.put(MemeEmojiDdbConstants.FIELD_DELETED_AT,
        memeEmojiPack.getDeletedAt() != null ? instantAttr(memeEmojiPack.getDeletedAt()) : nullAttr());
    item.put(MemeEmojiDdbConstants.FIELD_REASON,
        memeEmojiPack.getReason() != null ? stringAttr(memeEmojiPack.getReason().getCode()) : nullAttr());
    return item;
  }
}
