package com.memecommerce.memeemoji.infra.repository;

import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.APPROVE_REJECT_COMMON_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_CREATE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_PATCH_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_PATCH_FINAL_IMAGE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_RESTORE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_SOFT_DELETE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CREATE_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CREATE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.FIELD_ID;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.PATCH_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.PATCH_FINAL_IMAGE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.PATCH_FINAL_IMAGE_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.PATCH_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.RESTORE_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.RESTORE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.SOFT_DELETE_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.SOFT_DELETE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.STATUS_FINAL_PENDING;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_DESCRIPTION;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_DETAILS;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_EMOJI_ILLUSTRATOR;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_FALSE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_FEE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_FINAL_PENDING;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_FROM_STATUS;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_MEME_EMOJI_IMAGE_REFS;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_NAME;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_NULL;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_OWNER_SUB;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_REASON;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_REJECTED;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_TO_STATUS;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_TRUE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_UPDATED_AT;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_VER_INC;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.infra.mapper.ApproveMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiUpdateExpression;
import com.memecommerce.memeemoji.infra.mapper.RejectMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

@RequiredArgsConstructor
public class MemeEmojiAtomicRepositoryImplV1 implements MemeEmojiAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiValidator validator;

  @Override
  public void createDraft(MemeEmojiPack memeEmojiPack) {
    // 1) ??ν븷 draft ?뷀떚?곕? 癒쇱? 寃利?
    validator.validateCreate(memeEmojiPack);

    // 2) domain ?뷀떚?곕? DynamoDB item?쇰줈 蹂??
    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmojiPack);

    // 3) ?숈씪 id媛 ?놁쓣 ?뚮쭔 draft瑜???ν븯?꾨줉 put ?붿껌??援ъ꽦
    PutItemRequest putItemRequest =
        PutItemRequest.builder()
            .tableName(table)
            .item(item)
            .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .build();

    // 4) draft ??μ쓣 ?ㅼ젣濡??섑뻾
    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public MemeEmojiPack patch(PatchMemeEmojiCommand command, Instant now) {
    // 1) patch ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validatePatch(
        command.getId(),
        command.getOwnerSub(),
        command.getName(),
        command.getDescription(),
        now);

    // 2) ?섏젙 ???key? 蹂寃?媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_OWNER_SUB, MemeEmojiItemMapper.stringAttr(command.getOwnerSub()));
    values.put(VALUE_NAME, MemeEmojiItemMapper.stringAttr(command.getName()));
    values.put(VALUE_DESCRIPTION, MemeEmojiItemMapper.stringAttr(command.getDescription()));
    values.put(
        VALUE_DETAILS,
        command.getDetails() == null
            ? MemeEmojiItemMapper.nullAttr()
            : MemeEmojiItemMapper.stringAttr(command.getDetails()));
    values.put(
        VALUE_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(VALUE_TO_STATUS, MemeEmojiItemMapper.stringAttr("PENDING"));
    values.put(VALUE_NULL, MemeEmojiItemMapper.nullAttr());
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) ?뚯쑀?먯씠硫댁꽌 ??젣?섏? ?딆? ??ぉ留?patch update瑜??섑뻾
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(PATCH_MEME_EMOJI)
            .conditionExpression(CONDITION_PATCH_MEME_EMOJI)
            .expressionAttributeNames(PATCH_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    // 4) 媛깆떊??理쒖떊 ?덉퐫?쒕? domain 紐⑤뜽濡?蹂듭썝?댁꽌 諛섑솚
    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command, Instant now) {
    validator.validateId(command.getId());
    validator.validateStatus(command.getFromStatus());
    validator.validateStatus(command.getToStatus());

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_FROM_STATUS, MemeEmojiItemMapper.stringAttr(command.getFromStatus().getCode()));
    values.put(VALUE_TO_STATUS, MemeEmojiItemMapper.stringAttr(command.getToStatus().getCode()));
    values.put(VALUE_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(VALUE_REASON, command.getReason() == null
        ? MemeEmojiItemMapper.nullAttr()
        : MemeEmojiItemMapper.stringAttr(command.getReason().getCode()));
    values.put(VALUE_REJECTED, MemeEmojiItemMapper.boolAttr(command.isFinalRejected()));
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(PATCH_FINAL_IMAGE)
            .conditionExpression(CONDITION_PATCH_FINAL_IMAGE)
            .expressionAttributeNames(PATCH_FINAL_IMAGE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command, Instant now) {
    // 1) draft ?뱀씤 ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);

    // 2) ?뱀씤 二쇱껜蹂??뱀씤 ?뚮옒洹몄? 議곌굔?앹쓣 湲곗??쇰줈 ?먯옄??update瑜??섑뻾
    return updateApproval(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        true);
  }

  @Override
  public MemeEmojiPack rejectDraft(RejectMemeEmojiDraftCommand command, Instant now) {
    // 1) draft 諛섎젮 ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);

    // 2) 諛섎젮 ?뚮옒洹몃? 癒쇱? ?④꺼 ?댄썑 ?뱀씤?쇰줈 ?ㅼ쭛?덉? ?딄쾶 泥섎━
    return updateRejection(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        true);
  }

  @Override
  public MemeEmojiPack create(CreateMemeEmojiCommand command, Instant now) {
    // 1) final ?뱀씤 ?湲??꾪솚???꾩슂??id/owner/status瑜?癒쇱? 寃利?
    validator.validateId(command.getId());
    validator.validateEmojiIllustrator(command.getEmojiIllustrator());
    validator.validateStatus(command.getFromStatus());

    // 2) owner? ?댁쟾 ?곹깭 議곌굔???ы븿??key/蹂寃?媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(
        VALUE_EMOJI_ILLUSTRATOR,
        MemeEmojiItemMapper.stringAttr(command.getEmojiIllustrator()));
    values.put(VALUE_FROM_STATUS, MemeEmojiItemMapper.stringAttr(command.getFromStatus().getCode()));
    values.put(VALUE_FINAL_PENDING, MemeEmojiItemMapper.stringAttr(STATUS_FINAL_PENDING));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(
        VALUE_MEME_EMOJI_IMAGE_REFS,
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(VALUE_FEE, MemeEmojiItemMapper.decimalAttr(command.getFee()));
    values.put(VALUE_NULL, MemeEmojiItemMapper.nullAttr());
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) APPROVED ?곹깭?대㈃??owner媛 留욌뒗 寃쎌슦?먮쭔 FINAL_PENDING?쇰줈 ?꾪솚
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(CREATE_MEME_EMOJI)
            .conditionExpression(CONDITION_CREATE_MEME_EMOJI)
            .expressionAttributeNames(CREATE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    // 4) 媛깆떊??理쒖떊 ?덉퐫?쒕? domain 紐⑤뜽濡?蹂듭썝?댁꽌 諛섑솚
    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command, Instant now) {
    // 1) final ?뱀씤 ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);

    // 2) ?뱀씤 二쇱껜蹂??뱀씤 ?뚮옒洹몄? 議곌굔?앹쓣 湲곗??쇰줈 ?먯옄??update瑜??섑뻾
    return updateApproval(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        false,
        command.getMemeEmojiImageRefs());
  }

  @Override
  public MemeEmojiPack rejectFinal(RejectMemeEmojiFinalCommand command, Instant now) {
    // 1) final 諛섎젮 ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);

    // 2) 諛섎젮 ?뚮옒洹몃? 癒쇱? ?④꺼 ?댄썑 ?뱀씤?쇰줈 ?ㅼ쭛?덉? ?딄쾶 泥섎━
    return updateRejection(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        false,
        command.getMemeEmojiImageRefs());
  }

  @Override
  public void softDelete(DeleteMemeEmojiCommand command, Instant now) {
    // 1) soft delete ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateSoftDelete(command.getId(), now);

    // 2) ??젣 ???key? 蹂寃?媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_TRUE, MemeEmojiItemMapper.boolAttr(true));
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) ?뚯쑀?먯씠硫댁꽌 ?꾩쭅 ??젣?섏? ?딆? ??ぉ留?soft delete 泥섎━
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(SOFT_DELETE_MEME_EMOJI)
            .conditionExpression(CONDITION_SOFT_DELETE_MEME_EMOJI)
            .expressionAttributeNames(SOFT_DELETE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .build();

    // 4) soft delete update瑜??ㅼ젣濡??섑뻾
    dynamoDbClient.updateItem(request);
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command, Instant now) {
    // 1) restore ?붿껌 ?뚮씪誘명꽣瑜?癒쇱? 寃利?
    validator.validateRestore(command.getId(), now);

    // 2) 蹂듭썝 ???key? 蹂寃?媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_TRUE, MemeEmojiItemMapper.boolAttr(true));
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) ?뚯쑀?먯씠硫댁꽌 ?대? ??젣????ぉ留?restore 泥섎━
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(RESTORE_MEME_EMOJI)
            .conditionExpression(CONDITION_RESTORE_MEME_EMOJI)
            .expressionAttributeNames(RESTORE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .build();

    // 4) restore update瑜??ㅼ젣濡??섑뻾
    dynamoDbClient.updateItem(request);
  }

  private MemeEmojiPack updateApproval(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String toStatus,
      Instant now,
      boolean isDraftStage) {
    return updateApproval(id, actor, fromStatus, toStatus, now, isDraftStage, null);
  }

  private MemeEmojiPack updateApproval(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String toStatus,
      Instant now,
      boolean isDraftStage,
      List<MemeEmojiImageRef> imageRefs) {
    // 1) ?④퀎? ?뱀씤 二쇱껜瑜?湲곗??쇰줈 update ?앷낵 議곌굔?앹쓣 ?좏깮
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(actor, isDraftStage);

    // 2) 怨듯넻 key/媛믨낵 ?곹깭 ?꾩씠 媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        ApproveMemeEmojiItemMapper.toValues(fromStatus, toStatus, now);
    if (imageRefs != null) {
      values.put(VALUE_MEME_EMOJI_IMAGE_REFS, MemeEmojiItemMapper.imageRefsAttr(imageRefs));
    }

    // 3) ?대? 諛섎젮?먭굅??媛숈? 二쇱껜媛 以묐났 ?뱀씤??寃쎌슦瑜?議곌굔?앹쑝濡?李⑤떒????媛깆떊
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(expression.updateExpression())
            .conditionExpression(expression.conditionExpression())
            .expressionAttributeNames(APPROVE_REJECT_COMMON_NAMES)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    // 4) 媛깆떊??理쒖떊 ?덉퐫?쒕? domain 紐⑤뜽濡?蹂듭썝?댁꽌 諛섑솚
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private MemeEmojiPack updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      MemeEmojiPackCancelReason reason,
      Instant now,
      boolean isDraftStage) {
    return updateRejection(id, actor, fromStatus, reason, now, isDraftStage, null);
  }

  private MemeEmojiPack updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      MemeEmojiPackCancelReason reason,
      Instant now,
      boolean isDraftStage,
      List<MemeEmojiImageRef> imageRefs) {
    // 1) ?④퀎? 諛섎젮 二쇱껜媛 ?좏슚?쒖? 癒쇱? ?뺤씤
    validator.validateRejectActor(actor, isDraftStage);

    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(isDraftStage);

    // 2) 怨듯넻 key/媛믨낵 諛섎젮 媛믪쓣 援ъ꽦
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        RejectMemeEmojiItemMapper.toValues(fromStatus, reason, now, isDraftStage);
    if (imageRefs != null) {
      values.put(VALUE_MEME_EMOJI_IMAGE_REFS, MemeEmojiItemMapper.imageRefsAttr(imageRefs));
    }

    // 3) ?꾩쭅 諛섎젮?섏? ?딆? 寃쎌슦?먮쭔 REJECTED ?꾩씠瑜??먯옄?곸쑝濡??섑뻾
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(expression.updateExpression())
            .conditionExpression(expression.conditionExpression())
            .expressionAttributeNames(APPROVE_REJECT_COMMON_NAMES)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    // 4) 媛깆떊??理쒖떊 ?덉퐫?쒕? domain 紐⑤뜽濡?蹂듭썝?댁꽌 諛섑솚
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private Map<String, AttributeValue> buildKey(String id) {
    return Map.of(FIELD_ID, MemeEmojiItemMapper.stringAttr(id));
  }

  private MemeEmojiPack toDomain(UpdateItemResponse response) {
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }

}
