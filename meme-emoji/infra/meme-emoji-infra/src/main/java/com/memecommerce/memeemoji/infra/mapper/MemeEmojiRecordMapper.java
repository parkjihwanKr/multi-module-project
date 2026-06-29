package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackRefundReason;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiRecordMapper extends MemeEmojiItemMapper {
  private MemeEmojiRecordMapper() {}

  public static MemeEmojiPack toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;
    return MemeEmojiPack.builder()
        .id(stringValue(item, MemeEmojiDdbSchema.FIELD_ID))
        .memeId(stringValue(item, MemeEmojiDdbSchema.FIELD_MEME_ID))
        .emojiId(stringValue(item, MemeEmojiDdbSchema.FIELD_EMOJI_ID))
        .name(stringValue(item, MemeEmojiDdbSchema.FIELD_NAME))
        .description(stringValue(item, MemeEmojiDdbSchema.FIELD_DESCRIPTION))
        .details(stringValue(item, MemeEmojiDdbSchema.FIELD_DETAILS))
        .memeEmojiImageRefs(
            imageRefsValue(item, MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS))
        .price(decimalValue(item, MemeEmojiDdbSchema.FIELD_PRICE))
        .fee(decimalValue(item, MemeEmojiDdbSchema.FIELD_FEE))
        .status(statusValue(item, MemeEmojiDdbSchema.FIELD_STATUS))
        .previousStatus(statusValue(item, MemeEmojiDdbSchema.FIELD_PREVIOUS_STATUS))
        .createdAt(instantValue(item, MemeEmojiDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, MemeEmojiDdbSchema.FIELD_UPDATED_AT))
        .isDeleted(boolValue(item, MemeEmojiDdbSchema.FIELD_IS_DELETED))
        .deletedAt(nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_DELETED_AT))
        .ver(longValue(item, MemeEmojiDdbSchema.FIELD_VER))
        .ownerSub(stringValue(item, MemeEmojiDdbSchema.FIELD_OWNER_SUB))
        .emojiIllustrator(stringValue(item, MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR))
        .draftApprovedByAdmin(boolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ADMIN))
        .draftApprovedByIllustrator(boolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR))
        .draftRejected(boolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_REJECTED))
        .finalApprovedByAdmin(boolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN))
        .finalApprovedByOwner(boolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER))
        .finalRejected(boolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_REJECTED))
        .cancelReason(MemeEmojiPackCancelReason.fromCode(stringValue(item, MemeEmojiDdbSchema.FIELD_CANCEL_REASON)))
        .refundReason(MemeEmojiPackRefundReason.fromCode(stringValue(item, MemeEmojiDdbSchema.FIELD_REFUND_REASON)))
        .tags(tagsValue(item, MemeEmojiDdbSchema.FIELD_TAGS))
        .searchable(boolValue(item, MemeEmojiDdbSchema.FIELD_SEARCHABLE))
        .searchBoostScore(longValue(item, MemeEmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE))
        .saleStartAt(nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_SALE_START_AT))
        .saleEndAt(nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_SALE_END_AT))
        .requestLimit(intValue(item, MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT))
        .build();
  }
}
