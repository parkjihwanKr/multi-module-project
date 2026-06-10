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
    // 1) 생성 대상 이모지 팩 검증
    emojiValidator.validateCreate(emojiPack);

    // 2) 도메인 객체를 DynamoDB 저장 Item으로 변환
    Map<String, AttributeValue> item = CreateEmojiItemMapper.toItem(emojiPack);

    // 3) 동일 ID가 없을 때만 저장되도록 PutItem 요청 생성
    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(emojiTable)
        .item(item)
        .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    try {
      // 4) 이모지 팩 신규 저장
      dynamoDbClient.putItem(putItemRequest);
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 동일 ID가 이미 존재하면 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiPack patch(PatchEmojiPackCommand patchEmojiPackCommand, Instant now) {
    // 1) 이모지 팩 수정 Command와 현재 시간 검증
    emojiValidator.validatePatch(patchEmojiPackCommand, now);

    // 2) 낙관적 락 버전이 일치하는 경우에만 수정되도록 UpdateItem 요청 생성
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
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.REVIEW_PENDING.getCode()),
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
      // 3) 이모지 팩 수정 후 변경된 전체 Item 반환
      UpdateItemResponse res = dynamoDbClient.updateItem(req);

      // 4) DynamoDB Item을 도메인 객체로 변환
      return EmojiItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 버전 불일치 또는 대상 없음은 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiPack approve(ApproveEmojiPackCommand approveEmojiPackCommand, Instant now) {
    // 1) 이모지 팩 승인 Command와 현재 시간 검증
    emojiValidator.validateApprove(approveEmojiPackCommand, now);

    // 2) 이미지별 승인/거절 결정을 이미지 참조 목록에 반영
    List<EmojiImageRef> reviewedImageRefs =
        applyImageDecisions(approveEmojiPackCommand.getEmojiImageRefs(),
            approveEmojiPackCommand.getImageDecisions());

    // 3) 이미지 검토 결과를 기준으로 이모지 팩의 다음 상태 결정
    EmojiPackStatus nextStatus = resolvePackStatus(reviewedImageRefs);

    // 4) PENDING 상태와 버전이 일치하는 경우에만 승인 결과가 반영되도록 UpdateItem 요청 생성
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(approveEmojiPackCommand.getId()))
        .updateExpression(EmojiDdbConstants.APPROVE_EMOJI)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_STATUS_PENDING_AND_VER)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
                EmojiDdbConstants.NAME_EMOJI_IMAGE_REFS, EmojiDdbConstants.EMOJI_IMAGE_REFS,
                EmojiDdbConstants.NAME_UPDATED_AT, EmojiDdbConstants.UPDATED_AT,
                EmojiDdbConstants.NAME_VER, EmojiDdbConstants.VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.REVIEW_PENDING.getCode()),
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
      // 5) 이모지 팩 승인 처리 후 변경된 전체 Item 반환
      UpdateItemResponse res = dynamoDbClient.updateItem(req);

      // 6) DynamoDB Item을 도메인 객체로 변환
      return EmojiItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      // 7) 상태/버전 조건이 맞지 않으면 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 8) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void softDelete(String id, Instant now) {
    // 1) 소프트 삭제 대상 ID와 현재 시간 검증
    emojiValidator.validateSoftDelete(id, now);

    // 2) 삭제되지 않은 이모지 팩만 소프트 삭제되도록 UpdateItem 요청 생성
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
      // 3) 이모지 팩 소프트 삭제 처리
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      // 4) 대상 없음 또는 이미 삭제된 상태는 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 5) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void restore(String id, Instant now) {
    // 1) 복구 대상 ID와 현재 시간 검증
    emojiValidator.validateRestore(id, now);

    // 2) 삭제 상태이면서 거절 상태가 아닌 이모지 팩만 복구되도록 UpdateItem 요청 생성
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(id))
        .updateExpression(EmojiDdbConstants.RESTORE_EMOJI)
        .conditionExpression(
            EmojiDdbConstants.CONDITION_EXISTS_ID_AND_DELETED_AND_NOT_REJECTED)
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
      // 3) 이모지 팩 복구 처리
      dynamoDbClient.updateItem(req);
    } catch (ConditionalCheckFailedException ccfe) {
      // 4) 대상 없음, 미삭제 상태, 거절 상태는 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 5) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef patchImage(PatchEmojiPackImageCommand command, Instant now) {
    // 1) 이모지 이미지 수정 Command와 현재 시간 검증
    emojiValidator.validatePatchImage(command, now);

    // 2) 이모지 팩 버전이 일치하는 경우에만 이미지 목록이 수정되도록 UpdateItem 요청 생성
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
                EmojiDdbConstants.VALUE_PENDING, AttributeValue.fromS(EmojiPackStatus.REVIEW_PENDING.getCode()),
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
      // 3) 이모지 이미지 수정 처리 후 변경된 전체 Item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) 변경된 이모지 팩에서 수정 대상 이미지 참조만 추출
      return EmojiItemMapper.toDomain(response.attributes())
          .getEmojiImageRefs()
          .stream()
          .filter(imageRef -> command.getEmojiImageId().equals(imageRef.getId()))
          .findFirst()
          .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 버전 불일치 또는 대상 없음은 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public EmojiImageRef replacePrimaryImage(
      ReplacePrimaryEmojiImageCommand command,
      Instant now) {
    // 1) 대표 이미지 변경 Command와 현재 시간 검증
    emojiValidator.validateReplacePrimaryImage(command, now);

    // 2) 이모지 팩 버전이 일치하는 경우에만 대표 이미지가 변경되도록 UpdateItem 요청 생성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(emojiTable)
        .key(EmojiRepositorySupport.pk(command.getEmojiPackId()))
        .updateExpression(EmojiDdbConstants.REPLACE_PRIMARY_EMOJI_IMAGE)
        .conditionExpression(EmojiDdbConstants.CONDITION_EXISTS_ID_AND_VER_AND_NOT_REJECTED)
        .expressionAttributeNames(
            Map.of(
                EmojiDdbConstants.NAME_ID, ID,
                EmojiDdbConstants.NAME_STATUS, EmojiDdbConstants.STATUS,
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
                EmojiDdbConstants.VALUE_REJECTED,
                AttributeValue.fromS(EmojiPackStatus.REJECTED.getCode()),
                EmojiDdbConstants.VALUE_VER_INC, AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 대표 이미지 변경 처리 후 변경된 전체 Item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) 변경된 이모지 팩에서 새 대표 이미지 참조만 추출
      return EmojiItemMapper.toDomain(response.attributes())
          .getEmojiImageRefs()
          .stream()
          .filter(imageRef -> command.getEmojiImageId().equals(imageRef.getId()))
          .findFirst()
          .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 버전 불일치 또는 대상 없음은 충돌 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }
  }

  private List<EmojiImageRef> applyImageDecisions(
      List<EmojiImageRef> imageRefs,
      List<ApproveEmojiPackImageDecision> decisions) {
    // 1) 이미지 참조 목록과 승인/거절 결정 목록 검증
    emojiValidator.validateImageDecisions(imageRefs, decisions);

    // 2) 이미지 ID를 기준으로 승인/거절 결정 Map 생성
    Map<String, ApproveEmojiPackImageDecision> decisionById =
        decisions.stream()
            .collect(Collectors.toMap(
                ApproveEmojiPackImageDecision::getId,
                Function.identity()));

    // 3) 각 이미지 참조에 승인/거절 결과 반영
    return imageRefs.stream()
        .map(imageRef -> applyImageDecision(imageRef, decisionById.get(imageRef.getId())))
        .toList();
  }

  private EmojiImageRef applyImageDecision(
      EmojiImageRef imageRef,
      ApproveEmojiPackImageDecision decision) {
    // 1) 승인된 이미지는 APPROVED 상태로 변경하고 거절 사유 제거
    if (decision.isApprove()) {
      return imageRef.toBuilder()
          .status(EmojiImageStatus.APPROVED)
          .rejectReason(null)
          .build();
    }

    // 2) 거절된 이미지는 REJECTED 상태로 변경하고 거절 사유 저장
    return imageRef.toBuilder()
        .status(EmojiImageStatus.REJECTED)
        .rejectReason(decision.getRejectReason())
        .build();
  }

  private EmojiPackStatus resolvePackStatus(List<EmojiImageRef> imageRefs) {
    // 1) 하나라도 거절된 이미지가 있는지 확인
    boolean hasRejected = imageRefs.stream()
        .anyMatch(imageRef -> EmojiImageStatus.REJECTED.equals(imageRef.getStatus()));

    // 2) 거절 이미지 존재 여부에 따라 이모지 팩 최종 상태 결정
    return hasRejected ? EmojiPackStatus.REJECTED : EmojiPackStatus.ACTIVE;
  }
}
