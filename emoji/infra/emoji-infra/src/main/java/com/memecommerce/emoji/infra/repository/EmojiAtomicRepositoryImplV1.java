package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;
import static com.memecommerce.emoji.infra.constants.EmojiDdbConstants.ID;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import com.memecommerce.emoji.infra.mapper.CreateEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.PatchEmojiItemMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.repository.EmojiAtomicRepositoryV1;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiAtomicRepositoryImplV1 implements EmojiAtomicRepositoryV1 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;
  private final EmojiValidator emojiValidator;

  public EmojiAtomicRepositoryImplV1(
      String emojiTable,
      DynamoDbClient dynamoDbClient,
      EmojiValidator emojiValidator) {
    this.emojiTable = EmojiRepositorySupport.requireTable(emojiTable);
    this.dynamoDbClient = EmojiRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.emojiValidator = EmojiRepositorySupport.requireEmojiValidator(emojiValidator);
  }

  @Override
  public void create(EmojiPack emojiPack) {
    emojiValidator.validateCreate(emojiPack);

    Map<String, AttributeValue> item = CreateEmojiItemMapper.toItem(emojiPack);

    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(emojiTable)
        .item(item)
        .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    try {
      dynamoDbClient.putItem(putItemRequest);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiPack patch(PatchEmojiPackCommand patchEmojiPackCommand, Instant now) {
    emojiValidator.validatePatch(patchEmojiPackCommand, now);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(patchEmojiPackCommand.getId()))
        .updateExpression(EmojiDdbConstants.UPDATE_PATCH_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_VER)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
                EmojiDdbConstants.NAME_NAME, EmojiDdbConstants.NAME,
                EmojiDdbConstants.NAME_DESCRIPTION, EmojiDdbConstants.DESCRIPTION,
                EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY, EmojiDdbConstants.PRIMARY_IMAGE_KEY,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_NAME, AttributeValue.fromS(patchEmojiPackCommand.getName()),
                EmojiDdbConstants.VALUE_DESCRIPTION,
                AttributeValue.fromS(PatchEmojiItemMapper.nullToEmpty(
                    patchEmojiPackCommand.getDescription())),
                EmojiDdbConstants.VALUE_PRIMARY_IMAGE_KEY, AttributeValue.fromS(
                    PatchEmojiItemMapper.nullToEmpty(
                        PatchEmojiItemMapper.resolvePrimaryImageKey(
                            patchEmojiPackCommand.getEmojiImageRefList())
                    )
                ),
                EmojiDdbConstants.VALUE_EMOJI_IMAGE_REFS, AttributeValue.builder()
                    .l(PatchEmojiItemMapper.toEmojiImageRefAttributeValues(
                        patchEmojiPackCommand.getEmojiImageRefList()))
                    .build(),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER, AttributeValue.fromN(
                    String.valueOf(patchEmojiPackCommand.getExpectedVer())),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return EmojiItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiPack approve(ApproveEmojiPackCommand approveEmojiPackCommand, Instant now) {
    emojiValidator.validateApprove(approveEmojiPackCommand, now);

    List<EmojiImageRef> reviewedImageRefs =
        applyImageDecisions(approveEmojiPackCommand.getEmojiImageRefs(),
            approveEmojiPackCommand.getImageDecisions());
    EmojiPackStatus nextStatus = resolvePackStatus(reviewedImageRefs);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(approveEmojiPackCommand.getId()))
        .updateExpression(EmojiDdbConstants.APPROVE_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING_AND_VER)
        // fields : prefix '#'
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_STATUS, AttributeValue.fromS(nextStatus.getCode()),
                EmojiDdbConstants.VALUE_EMOJI_IMAGE_REFS, AttributeValue.builder()
                    .l(CreateEmojiItemMapper.toEmojiImageRefAttributeValues(reviewedImageRefs))
                    .build(),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER, AttributeValue.fromN(
                    String.valueOf(approveEmojiPackCommand.getExpectedVer())),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return EmojiItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void softDelete(String id, Instant now){
    emojiValidator.validateSoftDelete(id, now);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(id))
        .updateExpression(EmojiDdbConstants.SOFT_DELETE_EMOJI)
        .conditionExpression(
            EmojiDdbConstants.CONDITION_EXISTS_ID_AND_NOT_DELETED)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_IS_DELETED, EmojiDdbConstants.IS_DELETED,
                EmojiDdbConstants.NAME_DELETED_AT, EmojiDdbConstants.DELETED_AT,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_TRUE, AttributeValue.fromBool(Boolean.TRUE),
                EmojiDdbConstants.VALUE_DELETE_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .build();

    try {
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void restore(String id, Instant now) {
    emojiValidator.validateRestore(id, now);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(id))
        .updateExpression(EmojiDdbConstants.RESTORE_EMOJI)
        .conditionExpression(
            EmojiDdbConstants.CONDITION_EXISTS_ID_AND_DELETED_AND_NOT_REJECTED)
        // fields : prefix '#'
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
                EmojiDdbConstants.NAME_IS_DELETED, EmojiDdbConstants.IS_DELETED,
                EmojiDdbConstants.NAME_DELETED_AT, EmojiDdbConstants.DELETED_AT,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        // value : prefix ':'
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_REJECTED, AttributeValue.fromS(EmojiPackStatus.REJECTED.getCode()),
                EmojiDdbConstants.VALUE_FALSE, AttributeValue.fromBool(Boolean.FALSE),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .build();

    try {
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now) {
    emojiValidator.validatePatchImage(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(command.getEmojiPackId()))
        .updateExpression(EmojiDdbConstants.UPDATE_PATCH_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_VER)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
                EmojiDdbConstants.NAME_NAME, EmojiDdbConstants.NAME,
                EmojiDdbConstants.NAME_DESCRIPTION, EmojiDdbConstants.DESCRIPTION,
                EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY, EmojiDdbConstants.PRIMARY_IMAGE_KEY,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.PENDING.getCode()),
                EmojiDdbConstants.VALUE_NAME, AttributeValue.fromS(command.getName()),
                EmojiDdbConstants.VALUE_DESCRIPTION,
                AttributeValue.fromS(PatchEmojiItemMapper.nullToEmpty(command.getDescription())),
                EmojiDdbConstants.VALUE_PRIMARY_IMAGE_KEY, AttributeValue.fromS(
                    PatchEmojiItemMapper.nullToEmpty(
                        PatchEmojiItemMapper.resolvePrimaryImageKey(command.getEmojiImageRefList())
                    )
                ),
                EmojiDdbConstants.VALUE_EMOJI_IMAGE_REFS, AttributeValue.builder()
                    .l(PatchEmojiItemMapper.toEmojiImageRefAttributeValues(
                        command.getEmojiImageRefList()))
                    .build(),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER, AttributeValue.fromN(
                    String.valueOf(command.getExpectedVer())),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return EmojiItemMapper.toDomain(response.attributes())
          .getEmojiImageRefs()
          .stream()
          .filter(imageRef -> command.getEmojiImageId().equals(imageRef.getId()))
          .findFirst()
          .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef replacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now) {
    emojiValidator.validateReplacePrimaryImage(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(command.getEmojiPackId()))
        .updateExpression(EmojiDdbConstants.REPLACE_PRIMARY_EMOJI_IMAGE)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_VER)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_PRIMARY_IMAGE_KEY, EmojiDdbConstants.PRIMARY_IMAGE_KEY,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PRIMARY_IMAGE_KEY, AttributeValue.fromS(
                    PatchEmojiItemMapper.resolvePrimaryImageKey(command.getEmojiImageRefList())),
                EmojiDdbConstants.VALUE_EMOJI_IMAGE_REFS, AttributeValue.builder()
                    .l(PatchEmojiItemMapper.toEmojiImageRefAttributeValues(
                        command.getEmojiImageRefList()))
                    .build(),
                EmojiDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()),
                EmojiDdbConstants.VALUE_VER, AttributeValue.fromN(
                    String.valueOf(command.getExpectedVer())),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return EmojiItemMapper.toDomain(response.attributes())
          .getEmojiImageRefs()
          .stream()
          .filter(imageRef -> command.getEmojiImageId().equals(imageRef.getId()))
          .findFirst()
          .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
    } catch (ConditionalCheckFailedException ccfe) {
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }
  private List<EmojiImageRef> applyImageDecisions(
      List<EmojiImageRef> imageRefs,
      List<ApproveEmojiPackImageDecision> decisions) {
    emojiValidator.validateImageDecisions(imageRefs, decisions);

    Map<String, ApproveEmojiPackImageDecision> decisionById =
        decisions.stream()
            .collect(Collectors.toMap(
                ApproveEmojiPackImageDecision::getId,
                Function.identity()));

    return imageRefs.stream()
        .map(imageRef -> applyImageDecision(imageRef, decisionById.get(imageRef.getId())))
        .toList();
  }

  private EmojiImageRef applyImageDecision(
      EmojiImageRef imageRef,
      ApproveEmojiPackImageDecision decision) {
    if (decision.isApprove()) {
      return imageRef.toBuilder()
          .status(EmojiImageStatus.APPROVED)
          .rejectReason(null)
          .build();
    }

    return imageRef.toBuilder()
        .status(EmojiImageStatus.REJECTED)
        .rejectReason(decision.getRejectReason())
        .build();
  }

  private EmojiPackStatus resolvePackStatus(List<EmojiImageRef> imageRefs) {
    boolean hasRejected = imageRefs.stream()
        .anyMatch(imageRef -> EmojiImageStatus.REJECTED.equals(imageRef.getStatus()));
    return hasRejected ? EmojiPackStatus.REJECTED : EmojiPackStatus.ACTIVE;
  }
}
