package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiFinalStage;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.constants.MemeEmojiDdbExpressions;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.ddb.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.ddb.support.MemeEmojiRepositorySupport;
import com.memecommerce.memeemoji.infra.mapper.ApproveMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiUpdateExpression;
import com.memecommerce.memeemoji.infra.mapper.RejectMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.port.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.PatchMemeEmojiFinalImageCommand;
import com.memecommerce.memeemoji.port.usecase.command.RefundMemeEmojiCommand;
import com.memecommerce.memeemoji.port.usecase.command.RejectMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.PatchMemeEmojiTxnCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class MemeEmojiAtomicRepositoryImplV1 implements MemeEmojiAtomicRepositoryV1 {

  private static final Logger log = LoggerFactory.getLogger(MemeEmojiAtomicRepositoryImplV1.class);

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiValidator validator;

  public MemeEmojiAtomicRepositoryImplV1(DynamoDbClient dynamoDbClient, String table,
      MemeEmojiValidator validator) {
    this.dynamoDbClient = MemeEmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiRepositorySupport.requireTable(table);
    this.validator = validator;
  }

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

    try {
      dynamoDbClient.putItem(putItemRequest);
    } catch (ConditionalCheckFailedException e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.DRAFT_ALREADY_EXISTS);
    } catch (DynamoDbException e) {
      throw toDynamoDbException(e);
    }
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

    try {
      return toDomain(dynamoDbClient.updateItem(request));
    } catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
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
    if (MemeEmojiFinalStage.fromStatus(command.getToStatus()) != null) {
      values.put(
          MemeEmojiDdbExpressions.valueFinalStage(),
          MemeEmojiItemMapper.stringAttr(MemeEmojiFinalStage.FINAL_REVIEW.getCode()));
    }
    if (MemeEmojiReviewStage.fromStatus(command.getToStatus()) != null) {
      values.put(
          MemeEmojiDdbExpressions.valueReviewStage(),
          reviewStageAttr(command.getToStatus()));
    }
    values.put(MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(),
        MemeEmojiItemMapper.imageRefsAttr(command.getMemeEmojiImageRefs()));
    values.put(MemeEmojiDdbExpressions.valueCommissionRejectReason(), command.getReason() == null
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
            .updateExpression(MemeEmojiDdbExpressions.removeReviewStageFromUpdate(
                MemeEmojiDdbExpressions.updatePatchFinalImage()))
            .conditionExpression(MemeEmojiDdbExpressions.conditionPatchFinalImage())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForPatchFinalImage())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      return toDomain(dynamoDbClient.updateItem(request));
    }catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }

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
  public MemeEmojiPack submitFinals(CreateMemeEmojiCommand command, Instant now) {
    validator.validateId(command.getId());
    validator.validateEmojiIllustrator(command.getEmojiIllustrator());
    validator.validateStatus(command.getFromStatus());

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(
        MemeEmojiDdbExpressions.valueEmojiIllustrator(),
        MemeEmojiItemMapper.stringAttr(command.getEmojiIllustrator()));
    values.put(MemeEmojiDdbExpressions.valueFromStatus(), MemeEmojiItemMapper.stringAttr(command.getFromStatus().getCode()));
    values.put(
        MemeEmojiDdbExpressions.valueToStatus(),
        MemeEmojiItemMapper.stringAttr(MemeEmojiPackStatus.FINAL_SUBMIT.getCode()));
    values.put(
        MemeEmojiDdbExpressions.valueFinalStage(),
        MemeEmojiItemMapper.stringAttr(MemeEmojiFinalStage.FINAL_REVIEW.getCode()));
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
        .updateExpression(MemeEmojiDdbExpressions.removeReviewStageFromUpdate(
                MemeEmojiDdbExpressions.updateCreateMemeEmoji()))
            .conditionExpression(MemeEmojiDdbExpressions.conditionCreateMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForCreateMemeEmoji())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      return toDomain(dynamoDbClient.updateItem(request));
    } catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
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
        command.getMemeEmojiImageRefs(), command);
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

    try {
      dynamoDbClient.updateItem(request);
    }catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command, Instant now) {
    validator.validateRestore(command.getId(), now);

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new HashMap<>();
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

    try {
      dynamoDbClient.updateItem(request);
    }catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
  }

  @Override
  public MemeEmojiPack refund(RefundMemeEmojiCommand command, Instant now) {
    validator.validateRefund(command, now);

    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        MemeEmojiDdbExpressions.valueRefundReason(),
        MemeEmojiItemMapper.stringAttr(command.getReasonCode()));
    values.put(MemeEmojiDdbExpressions.valueFalse(), MemeEmojiItemMapper.boolAttr(false));
    values.put(MemeEmojiDdbExpressions.valueUpdatedAt(), MemeEmojiItemMapper.instantAttr(now));
    values.put(MemeEmojiDdbExpressions.valueVerInc(), MemeEmojiItemMapper.numberAttr(1));
    values.put(
        MemeEmojiDdbExpressions.valueExpectedVer(),
        MemeEmojiItemMapper.numberAttr(command.getExpectedVer()));

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(MemeEmojiDdbExpressions.updateRefundMemeEmoji())
            .conditionExpression(MemeEmojiDdbExpressions.conditionRefundMemeEmoji())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForRefund())
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      return toDomain(dynamoDbClient.updateItem(request));
    }catch (Exception e) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    }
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
    return updateApproval(id, actor, fromStatus, toStatus, now, isDraftStage, imageRefs, null);
  }

  private MemeEmojiPack updateApproval(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String toStatus,
      Instant now,
      boolean isDraftStage,
      List<MemeEmojiImageRef> imageRefs,
      ApproveMemeEmojiFinalCommand approveFinalCommand) {
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(
            actor, isDraftStage, MemeEmojiPackStatus.fromCode(toStatus),
            approveFinalCommand != null && approveFinalCommand.hasProductMetadata());

    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        ApproveMemeEmojiItemMapper.toValues(fromStatus, toStatus, now, isDraftStage, actor);
    if (imageRefs != null) {
      values.put(MemeEmojiDdbExpressions.valueMemeEmojiImageRefs(), MemeEmojiItemMapper.imageRefsAttr(imageRefs));
    }
    if (approveFinalCommand != null && approveFinalCommand.hasProductMetadata()) {
      values.put(MemeEmojiDdbExpressions.valueName(), MemeEmojiItemMapper.stringAttr(approveFinalCommand.getName()));
      values.put(MemeEmojiDdbExpressions.valueDescription(), MemeEmojiItemMapper.stringAttr(approveFinalCommand.getDescription()));
      values.put(MemeEmojiDdbExpressions.valuePrice(), MemeEmojiItemMapper.decimalAttr(approveFinalCommand.getPrice()));
      values.put(MemeEmojiDdbExpressions.valueSaleStartAt(), MemeEmojiItemMapper.instantAttr(approveFinalCommand.getSaleStartAt()));
      values.put(MemeEmojiDdbExpressions.valueSaleEndAt(), MemeEmojiItemMapper.instantAttr(approveFinalCommand.getSaleEndAt()));
      values.put(MemeEmojiDdbExpressions.valueTags(), MemeEmojiItemMapper.tagsAttr(approveFinalCommand.getTags()));
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(expression.updateExpression())
            .conditionExpression(expression.conditionExpression())
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
                expression.updateExpression(), expression.conditionExpression()))
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      return toDomain(dynamoDbClient.updateItem(request));
    } catch (ConditionalCheckFailedException e) {
      log.info(
          "밈모지 최종 승인 조건 충돌: id={}, fromStatus={}, toStatus={}",
          id,
          fromStatus,
          toStatus);
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException e) {
      log.error(
          "밈모지 최종 승인 DynamoDB 오류: id={}, fromStatus={}, toStatus={}",
          id,
          fromStatus,
          toStatus,
          e);
      throw toDynamoDbException(e);
    }
  }

  private MemeEmojiPack updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
      Instant now,
      boolean isDraftStage) {
    return updateRejection(id, actor, fromStatus, reason, now, isDraftStage, null);
  }

  private MemeEmojiPack updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
      Instant now,
      boolean isDraftStage,
      List<MemeEmojiImageRef> imageRefs) {
    validator.validateRejectActor(actor, isDraftStage);

    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(
        isDraftStage,
        isDraftStage ? MemeEmojiPackStatus.DRAFT_REJECTED : MemeEmojiPackStatus.FINAL_REJECTED);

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
            .expressionAttributeNames(MemeEmojiDdbExpressions.namesForApproveReject(
                expression.updateExpression(), expression.conditionExpression()))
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

  private static AttributeValue reviewStageAttr(MemeEmojiPackStatus status) {
    MemeEmojiReviewStage reviewStage = MemeEmojiReviewStage.fromStatus(status);
    return reviewStage == null
        ? MemeEmojiItemMapper.nullAttr()
        : MemeEmojiItemMapper.stringAttr(reviewStage.getCode());
  }

  private static MemeEmojiCustomException toDynamoDbException(DynamoDbException exception) {
    String awsErrorCode =
        exception.awsErrorDetails() == null ? null : exception.awsErrorDetails().errorCode();
    MemeEmojiExceptionCode exceptionCode = switch (awsErrorCode == null ? "" : awsErrorCode) {
      case "AccessDeniedException" -> MemeEmojiExceptionCode.DYNAMODB_ACCESS_DENIED;
      case "ValidationException" -> MemeEmojiExceptionCode.DYNAMODB_VALIDATION_FAILED;
      case "ResourceNotFoundException" -> MemeEmojiExceptionCode.DYNAMODB_RESOURCE_NOT_FOUND;
      default -> MemeEmojiExceptionCode.DYNAMODB_PROCESSING_FAILED;
    };
    String detail = exception.getMessage();
    String message = detail == null || detail.isBlank()
        ? exceptionCode.getMessage()
        : exceptionCode.getMessage() + " 원인: " + detail;
    return new MemeEmojiCustomException(exceptionCode, message, exception);
  }

}
