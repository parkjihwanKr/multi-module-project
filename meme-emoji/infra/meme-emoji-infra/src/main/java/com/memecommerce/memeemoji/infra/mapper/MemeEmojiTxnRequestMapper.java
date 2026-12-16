package com.memecommerce.memeemoji.infra.mapper;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class MemeEmojiTxnRequestMapper {
  private MemeEmojiTxnRequestMapper(){}

  public static Put buildCreateMemeEmojiPut(String memeEmojiTable, MemeEmojiPack memeEmojiPack){
    return Put.builder()
        .tableName(memeEmojiTable)
        .item(CreateMemeEmojiItemMapper.toItem(memeEmojiPack))
        .conditionExpression(MemeEmojiDdbExpressions.conditionCreateDraft())
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateDraft())
        .build();
  }

  public static Update buildPatchMemeEmojiUpdate(
      String memeEmojiTable, PatchMemeEmojiTxnCommand command, Instant now){
    return Update.builder()
        .tableName(memeEmojiTable)
        .key(buildKey(command.getId()))
        .updateExpression(MemeEmojiDdbExpressions.updatePatchMemeEmoji())
        .conditionExpression(MemeEmojiDdbExpressions.conditionPatchMemeEmoji())
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForPatchMemeEmoji())
        .expressionAttributeValues(valuesForPatch(command, now))
        .build();
  }

  public static Update buildApproveMemeEmojiDraftUpdate(
      String memeEmojiTable, ApproveMemeEmojiDraftTxnCommand command, Instant now){
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(
            command.getActor(), true, command.getToStatus());

    Map<String, AttributeValue> values = ApproveMemeEmojiItemMapper.toValues(
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        true,
        command.getActor());
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));

    // 상태·승인 플래그·버전 조건으로 동일 승인자의 중복 처리와 상태 경합을 모두 차단한다.
    String conditionExpression = expression.conditionExpression()
        + " AND " + MemeEmojiDdbExpressions.nameVer()
        + " = " + MemeEmojiDdbExpressions.valueExpectedVer();
    return Update.builder()
        .tableName(memeEmojiTable)
        .key(buildKey(command.getId()))
        .updateExpression(expression.updateExpression())
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
            expression.updateExpression(), conditionExpression))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildRejectMemeEmojiDraftUpdate(
      String memeEmojiTable, RejectMemeEmojiDraftTxnCommand command, Instant now){
    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(
        true, MemeEmojiPackStatus.DRAFT_REJECTED);
    Map<String, AttributeValue> values = RejectMemeEmojiItemMapper.toValues(
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        true);
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));

    String conditionExpression = expression.conditionExpression()
        + " AND " + MemeEmojiDdbExpressions.nameVer()
        + " = " + MemeEmojiDdbExpressions.valueExpectedVer();
    return Update.builder()
        .tableName(memeEmojiTable)
        .key(buildKey(command.getId()))
        .updateExpression(expression.updateExpression())
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
            expression.updateExpression(), conditionExpression))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildApproveMemeEmojiFinalUpdate(
      String memeEmojiTable, ApproveMemeEmojiFinalTxnCommand command, Instant now) {
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(
            command.getActor(), false, command.getToStatus());

    Map<String, AttributeValue> values = ApproveMemeEmojiItemMapper.toValues(
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        false,
        command.getActor());
    values.put(
        MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(),
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));

    String conditionExpression = expression.conditionExpression()
        + " AND " + MemeEmojiDdbExpressions.nameVer()
        + " = " + MemeEmojiDdbExpressions.valueExpectedVer();
    return Update.builder()
        .tableName(memeEmojiTable)
        .key(buildKey(command.getId()))
        .updateExpression(expression.updateExpression())
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
            expression.updateExpression(), conditionExpression))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildRejectMemeEmojiFinalUpdate(
      String memeEmojiTable, RejectMemeEmojiFinalTxnCommand command, Instant now) {
    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(
        false, MemeEmojiPackStatus.FINAL_REJECTED);
    Map<String, AttributeValue> values = RejectMemeEmojiItemMapper.toValues(
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        false);
    values.put(
        MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(),
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));
    if (command.isDecreaseRequestLimit()) {
      values.put(
          MemeEmojiDdbExpressions.valueRequestLimitDec(),
          MemeEmojiItemMapper.numberAttr(-1));
      values.put(
          MemeEmojiDdbExpressions.valueRequestLimitMin(),
          MemeEmojiItemMapper.numberAttr(0));
    }

    String updateExpression = expression.updateExpression();
    String conditionExpression = expression.conditionExpression()
        + " AND " + MemeEmojiDdbExpressions.nameVer()
        + " = " + MemeEmojiDdbExpressions.valueExpectedVer();
    if (command.isDecreaseRequestLimit()) {
      updateExpression += ", " + MemeEmojiDdbExpressions.nameRequestLimit()
          + " " + MemeEmojiDdbExpressions.valueRequestLimitDec();
      conditionExpression += " AND " + MemeEmojiDdbExpressions.nameRequestLimit()
          + " > " + MemeEmojiDdbExpressions.valueRequestLimitMin();
    }

    return Update.builder()
        .tableName(memeEmojiTable)
        .key(buildKey(command.getId()))
        .updateExpression(updateExpression)
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
            updateExpression, conditionExpression))
        .expressionAttributeValues(values)
        .build();
  }

  private static Map<String, AttributeValue> buildKey(String id) {
    return Map.of(MemeEmojiDdbSchema.FIELD_ID, MemeEmojiItemMapper.stringAttr(id));
  }

  private static Map<String, AttributeValue> valuesForPatch(
      PatchMemeEmojiTxnCommand command, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueOwnerSub(),
        MemeEmojiItemMapper.stringAttr(command.getOwnerSub()));
    values.put(MemeEmojiDdbExpressions.valueName(),
        MemeEmojiItemMapper.stringAttr(command.getName()));
    values.put(MemeEmojiDdbExpressions.valueDescription(),
        MemeEmojiItemMapper.stringAttr(command.getDescription()));
    values.put(MemeEmojiDdbExpressions.valueDetails(),
        command.getDetails() == null
            ? MemeEmojiItemMapper.nullAttr()
            : MemeEmojiItemMapper.stringAttr(command.getDetails()));
    values.put(MemeEmojiDdbExpressions.valuePrice(),
        MemeEmojiItemMapper.decimalAttr(command.getPrice()));
    values.put(MemeEmojiDdbExpressions.valueTags(),
        MemeEmojiItemMapper.tagsAttr(command.getTags()));
    values.put(MemeEmojiDdbExpressions.valueSearchable(),
        MemeEmojiItemMapper.boolAttr(command.getSearchable()));
    values.put(MemeEmojiDdbExpressions.valueSaleStartAt(),
        MemeEmojiItemMapper.instantAttr(command.getSaleStartAt()));
    values.put(MemeEmojiDdbExpressions.valueSaleEndAt(),
        MemeEmojiItemMapper.instantAttr(command.getSaleEndAt()));
    values.put(MemeEmojiDdbExpressions.valueToStatus(),
        MemeEmojiItemMapper.stringAttr(MemeEmojiPackStatus.REVIEW_PENDING.getCode()));
    values.put(
        MemeEmojiDdbExpressions.valueReviewStage(),
        MemeEmojiItemMapper.stringAttr(MemeEmojiReviewStage.DRAFT_REVIEW.getCode()));
    values.put(MemeEmojiDdbExpressions.valueNull(), MemeEmojiItemMapper.nullAttr());
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));
    return values;
  }
}
