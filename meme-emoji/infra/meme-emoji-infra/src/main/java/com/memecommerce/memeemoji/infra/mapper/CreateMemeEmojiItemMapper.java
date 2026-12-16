package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CreateMemeEmojiItemMapper extends MemeEmojiItemMapper {
  private CreateMemeEmojiItemMapper() {}

  public static Map<String, AttributeValue> toItem(MemeEmojiPack memeEmojiPack) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(MemeEmojiDdbSchema.FIELD_ID, stringAttr(memeEmojiPack.getId()));
    item.put(MemeEmojiDdbSchema.FIELD_MEME_ID, stringAttr(memeEmojiPack.getMemeId()));
    item.put(MemeEmojiDdbSchema.FIELD_EMOJI_ID, stringAttr(memeEmojiPack.getEmojiId()));
    item.put(MemeEmojiDdbSchema.FIELD_OWNER_SUB, stringAttr(memeEmojiPack.getOwnerSub()));
    item.put(MemeEmojiDdbSchema.FIELD_OWNER_NICKNAME, stringAttr(memeEmojiPack.getOwnerNickname()));
    item.put(MemeEmojiDdbSchema.FIELD_EMOJI_ILLUSTRATOR, stringAttr(memeEmojiPack.getEmojiIllustrator()));
    item.put(MemeEmojiDdbSchema.FIELD_NAME, stringAttr(memeEmojiPack.getName()));
    item.put(MemeEmojiDdbSchema.FIELD_DESCRIPTION, stringAttr(memeEmojiPack.getDescription()));
    if (memeEmojiPack.getMemeEmojiImageRefs() != null
        && !memeEmojiPack.getMemeEmojiImageRefs().isEmpty()) {
      item.put(
          MemeEmojiDdbSchema.FIELD_MEME_EMOJI_IMAGE_REFS,
          imageRefsAttr(memeEmojiPack.getMemeEmojiImageRefs()));
    }
    if (memeEmojiPack.getPrice() != null) {
      item.put(MemeEmojiDdbSchema.FIELD_PRICE, decimalAttr(memeEmojiPack.getPrice()));
    }
    item.put(MemeEmojiDdbSchema.FIELD_FEE, decimalAttr(memeEmojiPack.getFee()));
    item.put(MemeEmojiDdbSchema.FIELD_STATUS, stringAttr(memeEmojiPack.getStatus().getCode()));
    MemeEmojiReviewStage reviewStage =
        MemeEmojiReviewStage.fromStatus(memeEmojiPack.getStatus());
    if (reviewStage != null) {
      item.put(MemeEmojiDdbSchema.FIELD_REVIEW_STAGE, stringAttr(reviewStage.getCode()));
    }
    item.put(MemeEmojiDdbSchema.FIELD_PREVIOUS_STATUS,
        memeEmojiPack.getPreviousStatus() == null
            ? nullAttr()
            : stringAttr(memeEmojiPack.getPreviousStatus().getCode()));
    item.put(MemeEmojiDdbSchema.FIELD_TAGS, tagsAttr(memeEmojiPack.getTags()));
    item.put(MemeEmojiDdbSchema.FIELD_SEARCHABLE, boolAttr(memeEmojiPack.getSearchable()));
    item.put(MemeEmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE,
        numberAttr(memeEmojiPack.getSearchBoostScore()));
    if (memeEmojiPack.getSaleStartAt() != null) {
      item.put(MemeEmojiDdbSchema.FIELD_SALE_START_AT, instantAttr(memeEmojiPack.getSaleStartAt()));
    }
    if (memeEmojiPack.getSaleEndAt() != null) {
      item.put(MemeEmojiDdbSchema.FIELD_SALE_END_AT, instantAttr(memeEmojiPack.getSaleEndAt()));
    }
    item.put(MemeEmojiDdbSchema.FIELD_REQUEST_LIMIT, numberAttr(memeEmojiPack.getRequestLimit()));
    item.put(MemeEmojiDdbSchema.FIELD_IS_DELETED, boolAttr(memeEmojiPack.getIsDeleted()));
    // StatusCreatedAtIndex의 sort key는 CloudFormation에서 Number로 선언되어 있다.
    item.put(
        MemeEmojiDdbSchema.FIELD_CREATED_AT,
        numberAttr(memeEmojiPack.getCreatedAt().toEpochMilli()));
    item.put(
        MemeEmojiDdbSchema.FIELD_UPDATED_AT,
        numberAttr(memeEmojiPack.getUpdatedAt().toEpochMilli()));
    item.put(MemeEmojiDdbSchema.FIELD_VER, numberAttr(memeEmojiPack.getVer()));
    item.put(MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ADMIN, boolAttr(memeEmojiPack.getDraftApprovedByAdmin()));
    item.put(MemeEmojiDdbSchema.FIELD_DRAFT_APPROVED_BY_ILLUSTRATOR, boolAttr(memeEmojiPack.getDraftApprovedByIllustrator()));
    item.put(MemeEmojiDdbSchema.FIELD_DRAFT_REJECTED, boolAttr(memeEmojiPack.getDraftRejected()));
    item.put(MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_ADMIN, boolAttr(memeEmojiPack.getFinalApprovedByAdmin()));
    item.put(MemeEmojiDdbSchema.FIELD_FINAL_APPROVED_BY_OWNER, boolAttr(memeEmojiPack.getFinalApprovedByOwner()));
    item.put(MemeEmojiDdbSchema.FIELD_FINAL_REJECTED, boolAttr(memeEmojiPack.getFinalRejected()));

    item.put(MemeEmojiDdbSchema.FIELD_DELETED_AT,
        memeEmojiPack.getDeletedAt() != null ? instantAttr(memeEmojiPack.getDeletedAt()) : nullAttr());
    item.put(MemeEmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON,
        memeEmojiPack.getCommissionRejectReason() != null ? stringAttr(memeEmojiPack.getCommissionRejectReason().getCode()) : nullAttr());
    return item;
  }
}
