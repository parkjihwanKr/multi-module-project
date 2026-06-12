package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbSchema;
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
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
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
    validator.validateCreate(memeEmojiPack);

    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmojiPack);

    PutItemRequest putItemRequest =
        PutItemRequest.builder()
            .tableName(table)
            .item(item)
            .conditionExpression(MemeEmojiDdbExpressions.conditionCreateDraft())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateDraft())
            .build();

    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public MemeEmojiPack patch(PatchMemeEmojiTxnCommand command, Instant now) {
    validator.validatePatch(
        command.getId(),
        command.getOwnerSub(),
        command.getName(),
        command.getDescription(),
        now);

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueOwnerSub(), MemeEmojiItemMapper.stringAttr(command.getOwnerSub()));
    values.put(MemeEmojiDdbExpressions.valueName(), MemeEmojiItemMapper.stringAttr(command.getName()));
    values.put(MemeEmojiDdbExpressions.valueDescription(), MemeEmojiItemMapper.stringAttr(command.getDescription()));
    values.put(
        MemeEmojiDdbExpressions.valueDetails(),
        command.getDetails() == null
            ? MemeEmojiItemMapper.nullAttr()
            : MemeEmojiItemMapper.stringAttr(command.getDetails()));
    values.put(MemeEmojiDdbExpressions.valuePrice(), MemeEmojiItemMapper.decimalAttr(command.getPrice()));
    values.put(MemeEmojiDdbExpressions.valueTags(), MemeEmojiItemMapper.tagsAttr(command.getTags()));
    values.put(MemeEmojiDdbExpressions.valueSearchable(), MemeEmojiItemMapper.boolAttr(command.getSearchable()));
    values.put(MemeEmojiDdbExpressions.valueSaleStartAt(), MemeEmojiItemMapper.instantAttr(command.getSaleStartAt()));
    values.put(MemeEmojiDdbExpressions.valueSaleEndAt(), MemeEmojiItemMapper.instantAttr(command.getSaleEndAt()));
    values.put(
        MemeEmojiDdbExpressions.valueToStatus(),
        MemeEmojiItemMapper.stringAttr(MemeEmojiPackStatus.REVIEW_PENDING.getCode()));
    values.put(MemeEmojiDdbExpressions.valueNull(), MemeEmojiItemMapper.nullAttr());
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updatePatchMemeEmoji())
            .conditionExpression(MemeEmojiDdbExpressions.conditionPatchMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForPatchMemeEmoji())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack patchFinalImage(PatchMemeEmojiFinalImageCommand command, Instant now) {
    validator.validateId(command.getId());
    validator.validateStatus(command.getFromStatus());
    validator.validateStatus(command.getToStatus());

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), MemeEmojiItemMapper.stringAttr(command.getFromStatus().getCode()));
    values.put(MemeEmojiDdbExpressions.valueToStatus(), MemeEmojiItemMapper.stringAttr(command.getToStatus().getCode()));
    values.put(MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(),
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(MemeEmojiDdbExpressions.valueReason(), command.getReason() == null
        ? MemeEmojiItemMapper.nullAttr()
        : MemeEmojiItemMapper.stringAttr(command.getReason().getCode()));
    values.put(MemeEmojiDdbExpressions.valueRejected(), MemeEmojiItemMapper.boolAttr(command.isFinalRejected()));
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updatePatchFinalImage())
            .conditionExpression(MemeEmojiDdbExpressions.conditionPatchFinalImage())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForPatchFinalImage())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack approveDraft(ApproveMemeEmojiDraftCommand command, Instant now) {
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);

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
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);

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
    validator.validateId(command.getId());
    validator.validateEmojiIllustrator(command.getEmojiIllustrator());
    validator.validateStatus(command.getFromStatus());

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(
        MemeEmojiDdbExpressions.valueEmojiIllustrator(),
        MemeEmojiItemMapper.stringAttr(command.getEmojiIllustrator()));
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), MemeEmojiItemMapper.stringAttr(command.getFromStatus().getCode()));
    values.put(MemeEmojiDdbExpressions.valueFinalPending(), MemeEmojiItemMapper.stringAttr(MemeEmojiDdbExpressions.statusFinalPending()));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(
        MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(),
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(MemeEmojiDdbExpressions.valueFee(), MemeEmojiItemMapper.decimalAttr(command.getFee()));
    values.put(MemeEmojiDdbExpressions.valueNull(), MemeEmojiItemMapper.nullAttr());
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updateCreateMemeEmoji())
            .conditionExpression(MemeEmojiDdbExpressions.conditionCreateMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateMemeEmoji())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmojiPack approveFinal(ApproveMemeEmojiFinalCommand command, Instant now) {
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);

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
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);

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
    validator.validateSoftDelete(command.getId(), now);

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueTrue(), MemeEmojiItemMapper.boolAttr(true));
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updateSoftDeleteMemeEmoji())
            .conditionExpression(MemeEmojiDdbExpressions.conditionSoftDeleteMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForSoftDelete())
            .expressionAttributeValues(values)
            .build();

    dynamoDbClient.updateItem(request);
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command, Instant now) {
    validator.validateRestore(command.getId(), now);

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(MemeEmojiDdbExpressions.valueTrue(), MemeEmojiItemMapper.boolAttr(true));
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updateRestoreMemeEmoji())
            .conditionExpression(MemeEmojiDdbExpressions.conditionRestoreMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForRestore())
            .expressionAttributeValues(values)
            .build();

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
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(actor, isDraftStage);

    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        ApproveMemeEmojiItemMapper.toValues(fromStatus, toStatus, now);
    if (imageRefs != null) {
      values.put(MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(), MemeEmojiItemMapper.imageRefsAttr(imageRefs));
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(expression.updateExpression())
            .conditionExpression(expression.conditionExpression())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveRejectCommon())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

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
    validator.validateRejectActor(actor, isDraftStage);

    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(isDraftStage);

    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        RejectMemeEmojiItemMapper.toValues(fromStatus, reason, now, isDraftStage);
    if (imageRefs != null) {
      values.put(MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(), MemeEmojiItemMapper.imageRefsAttr(imageRefs));
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(expression.updateExpression())
            .conditionExpression(expression.conditionExpression())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveRejectCommon())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    return toDomain(dynamoDbClient.updateItem(request));
  }

  private Map<String, AttributeValue> buildKey(String id) {
    return Map.of(MemeEmojiDdbSchema.FIELD_ID, MemeEmojiItemMapper.stringAttr(id));
  }

  private MemeEmojiPack toDomain(UpdateItemResponse response) {
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }

}
