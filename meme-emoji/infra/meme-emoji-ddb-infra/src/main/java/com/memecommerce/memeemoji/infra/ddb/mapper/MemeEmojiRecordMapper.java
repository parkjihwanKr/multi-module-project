package com.memecommerce.memeemoji.infra.ddb.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackRefundReason;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiRecordMapper extends MemeEmojiItemMapper {
  private MemeEmojiRecordMapper() {}

  public static MemeEmojiPack toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;
    // A null under the new name records that the rejection was cleared.
    String rejectionField = item.containsKey(MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON)
        ? MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON
        : MemeEmojiDdbSchema.LEGACY_FIELD_CANCEL_REASON;
    return MemeEmojiPack.builder()
        .id(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_ID))
        .memeId(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_MEME_ID))
        .emojiId(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_EMOJI_ID))
        .name(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_NAME))
        .description(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_DESCRIPTION))
        .details(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_DETAILS))
        .memeEmojiImageRefs(
            MemeEmojiItemMapper.imageRefsValue(item, MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS))
        .price(MemeEmojiItemMapper.decimalValue(item, MemeEmojiDdbSchema.FIELD_PRICE))
        .fee(MemeEmojiItemMapper.decimalValue(item, MemeEmojiDdbSchema.FIELD_FEE))
        .status(MemeEmojiItemMapper.statusValue(item, MemeEmojiDdbSchema.FIELD_STATUS))
        .previousStatus(MemeEmojiItemMapper.statusValue(item, MemeEmojiDdbSchema.FIELD_PREVIOUS_STATUS))
        .createdAt(MemeEmojiItemMapper.instantOrEpochMilliValue(item, MemeEmojiDdbSchema.FIELD_CREATED_AT))
        .updatedAt(MemeEmojiItemMapper.instantOrEpochMilliValue(item, MemeEmojiDdbSchema.FIELD_UPDATED_AT))
        .isDeleted(MemeEmojiItemMapper.boolValue(item, MemeEmojiDdbSchema.FIELD_IS_DELETED))
        .deletedAt(MemeEmojiItemMapper.nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_DELETED_AT))
        .ver(MemeEmojiItemMapper.longValue(item, MemeEmojiDdbSchema.FIELD_VER))
        .ownerSub(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_OWNER_SUB))
        .ownerNickname(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_OWNER_NICKNAME))
        .emojiIllustrator(MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR))
        .draftApprovedByAdmin(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ADMIN))
        .draftApprovedByIllustrator(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR))
        .draftRejected(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_DRAFT_REJECTED))
        .finalApprovedByAdmin(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN))
        .finalApprovedByOwner(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER))
        .finalRejected(MemeEmojiItemMapper.nullableBoolValue(item, MemeEmojiDdbSchema.FIELD_FINAL_REJECTED))
        .commissionRejectReason(MemeEmojiPackCommissionRejectReason.fromCode(
            MemeEmojiItemMapper.stringValue(item, rejectionField)))
        .refundReason(MemeEmojiPackRefundReason.fromCode(
            MemeEmojiItemMapper.stringValue(item, MemeEmojiDdbSchema.FIELD_REFUND_REASON)))
        .tags(MemeEmojiItemMapper.tagsValue(item, MemeEmojiDdbSchema.FIELD_TAGS))
        .searchable(MemeEmojiItemMapper.boolValue(item, MemeEmojiDdbSchema.FIELD_SEARCHABLE))
        .searchBoostScore(MemeEmojiItemMapper.longValue(item, MemeEmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE))
        .saleStartAt(MemeEmojiItemMapper.nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_SALE_START_AT))
        .saleEndAt(MemeEmojiItemMapper.nullableInstantValue(item, MemeEmojiDdbSchema.FIELD_SALE_END_AT))
        .requestLimit(MemeEmojiItemMapper.intValue(item, MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT))
        .build();
  }
}
