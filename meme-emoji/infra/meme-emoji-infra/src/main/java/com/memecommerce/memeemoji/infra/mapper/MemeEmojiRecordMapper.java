package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiRecordMapper extends MemeEmojiItemMapper {
  private MemeEmojiRecordMapper() {}

  public static MemeEmojiPack toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;
    return MemeEmojiPack.Builder.builder()
        .id(stringValue(item, MemeEmojiDdbConstants.FIELD_ID))
        .memeId(stringValue(item, MemeEmojiDdbConstants.FIELD_MEME_ID))
        .emojiId(stringValue(item, MemeEmojiDdbConstants.FIELD_EMOJI_ID))
        .name(stringValue(item, MemeEmojiDdbConstants.FIELD_NAME))
        .description(stringValue(item, MemeEmojiDdbConstants.FIELD_DESCRIPTION))
        .details(stringValue(item, MemeEmojiDdbConstants.FIELD_DETAILS))
        .memeEmojiImageRefs(
            imageRefsValue(item, MemeEmojiDdbConstants.FIELD_MEME_EMOJI_IMAGE_REFS))
        .amount(decimalValue(item, MemeEmojiDdbConstants.FIELD_AMOUNT))
        .price(decimalValue(item, MemeEmojiDdbConstants.FIELD_PRICE))
        .fee(decimalValue(item, MemeEmojiDdbConstants.FIELD_FEE))
        .status(statusValue(item, MemeEmojiDdbConstants.FIELD_STATUS))
        .createdAt(instantValue(item, MemeEmojiDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, MemeEmojiDdbConstants.FIELD_UPDATED_AT))
        .isDeleted(boolValue(item, MemeEmojiDdbConstants.FIELD_IS_DELETED))
        .deletedAt(nullableInstantValue(item, MemeEmojiDdbConstants.FIELD_DELETED_AT))
        .ver(longValue(item, MemeEmojiDdbConstants.FIELD_VER))
        .ownerSub(stringValue(item, MemeEmojiDdbConstants.FIELD_OWNER_SUB))
        .emojiIllustrator(stringValue(item, MemeEmojiDdbConstants.FIELD_EMOJI_ILLUSTRATOR))
        .draftApprovedByAdmin(boolValue(item, MemeEmojiDdbConstants.FIELD_DRAFT_APPROVED_BY_ADMIN))
        .draftApprovedByIllustrator(boolValue(item, MemeEmojiDdbConstants.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR))
        .draftRejected(boolValue(item, MemeEmojiDdbConstants.FIELD_DRAFT_REJECTED))
        .finalApprovedByAdmin(boolValue(item, MemeEmojiDdbConstants.FIELD_FINAL_APPROVED_BY_ADMIN))
        .finalApprovedByOwner(boolValue(item, MemeEmojiDdbConstants.FIELD_FINAL_APPROVED_BY_OWNER))
        .finalRejected(boolValue(item, MemeEmojiDdbConstants.FIELD_FINAL_REJECTED))
        .reason(MemeEmojiPackCancelReason.fromCode(stringValue(item, MemeEmojiDdbConstants.FIELD_REASON)))
        .build();
  }
}
