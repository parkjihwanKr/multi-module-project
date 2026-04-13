package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Instant;
import java.util.HashMap;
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
  private static final String UPDATE_APPROVE_DRAFT_BY_ADMIN =
      "SET "
          + MemeEmojiDdbConstants.NAME_DRAFT_APPROVED_BY_ADMIN + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_TO_STATUS + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_NULL + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String UPDATE_APPROVE_DRAFT_BY_ILLUSTRATOR =
      "SET "
          + MemeEmojiDdbConstants.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_TO_STATUS + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_NULL + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String UPDATE_REJECT_DRAFT =
      "SET "
          + MemeEmojiDdbConstants.NAME_DRAFT_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_REJECTED + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_REASON + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String UPDATE_APPROVE_FINAL_BY_ADMIN =
      "SET "
          + MemeEmojiDdbConstants.NAME_FINAL_APPROVED_BY_ADMIN + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_TO_STATUS + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_NULL + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String UPDATE_APPROVE_FINAL_BY_OWNER =
      "SET "
          + MemeEmojiDdbConstants.NAME_FINAL_APPROVED_BY_OWNER + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_TO_STATUS + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_NULL + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String UPDATE_REJECT_FINAL =
      "SET "
          + MemeEmojiDdbConstants.NAME_FINAL_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_TRUE + ", "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_REJECTED + ", "
          + MemeEmojiDdbConstants.NAME_REASON + " = " + MemeEmojiDdbConstants.VALUE_REASON + ", "
          + MemeEmojiDdbConstants.NAME_UPDATED_AT + " = " + MemeEmojiDdbConstants.VALUE_UPDATED_AT + " "
          + "ADD " + MemeEmojiDdbConstants.NAME_VER + " " + MemeEmojiDdbConstants.VALUE_VER_INC;
  private static final String CONDITION_DRAFT_APPROVE_BY_ADMIN =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_DRAFT_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE + " AND "
          + MemeEmojiDdbConstants.NAME_DRAFT_APPROVED_BY_ADMIN + " = " + MemeEmojiDdbConstants.VALUE_FALSE;
  private static final String CONDITION_DRAFT_APPROVE_BY_ILLUSTRATOR =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_DRAFT_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE + " AND "
          + MemeEmojiDdbConstants.NAME_DRAFT_APPROVED_BY_ILLUSTRATOR + " = " + MemeEmojiDdbConstants.VALUE_FALSE;
  private static final String CONDITION_DRAFT_REJECT =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_DRAFT_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE;
  private static final String CONDITION_FINAL_APPROVE_BY_ADMIN =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_FINAL_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE + " AND "
          + MemeEmojiDdbConstants.NAME_FINAL_APPROVED_BY_ADMIN + " = " + MemeEmojiDdbConstants.VALUE_FALSE;
  private static final String CONDITION_FINAL_APPROVE_BY_OWNER =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_FINAL_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE + " AND "
          + MemeEmojiDdbConstants.NAME_FINAL_APPROVED_BY_OWNER + " = " + MemeEmojiDdbConstants.VALUE_FALSE;
  private static final String CONDITION_FINAL_REJECT =
      "attribute_exists(" + MemeEmojiDdbConstants.FIELD_ID + ") AND "
          + MemeEmojiDdbConstants.NAME_STATUS + " = " + MemeEmojiDdbConstants.VALUE_FROM_STATUS + " AND "
          + MemeEmojiDdbConstants.NAME_FINAL_REJECTED + " = " + MemeEmojiDdbConstants.VALUE_FALSE;

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiValidator validator;

  @Override
  public void createDraft(MemeEmoji memeEmoji) {
    // 1) 저장할 draft 엔티티를 먼저 검증
    validator.validateCreate(memeEmoji);
    // 2) domain 엔티티를 DynamoDB item으로 변환
    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmoji);
    // 3) 동일 id가 없을 때만 draft를 저장하도록 put 요청을 구성
    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(table)
        .item(item)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();
    // 4) draft 저장을 실제로 수행
    dynamoDbClient.putItem(putItemRequest);
  }

  @Override
  public MemeEmoji patch(PatchMemeEmojiCommand command, Instant now) {
    // 1) patch 요청 파라미터를 먼저 검증
    validator.validatePatch(
        command.getId(),
        command.getOwnerSub(),
        command.getName(),
        command.getDescription(),
        now);

    // 2) 수정 대상 key와 변경 값을 구성
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_OWNER_SUB, stringAttr(command.getOwnerSub()));
    values.put(MemeEmojiDdbConstants.VALUE_NAME, stringAttr(command.getName()));
    values.put(MemeEmojiDdbConstants.VALUE_DESCRIPTION, stringAttr(command.getDescription()));
    values.put(
        MemeEmojiDdbConstants.VALUE_DETAILS,
        command.getDetails() == null ? nullAttr() : stringAttr(command.getDetails()));
    values.put(MemeEmojiDdbConstants.VALUE_TO_STATUS, stringAttr("PENDING"));
    values.put(MemeEmojiDdbConstants.VALUE_NULL, nullAttr());
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, stringAttr(now.toString()));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));

    // 3) 소유자이면서 삭제되지 않은 항목만 patch update를 수행
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.PATCH_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_PATCH_MEME_EMOJI)
        .expressionAttributeNames(MemeEmojiDdbConstants.PATCH_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmoji approveDraft(ApproveMemeEmojiDraftCommand command, Instant now) {
    // 1) draft 승인 요청 파라미터를 먼저 검증
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);
    // 2) 승인 주체별 승인 플래그와 조건식을 기준으로 원자적 update를 수행
    return updateApproval(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        true);
  }

  @Override
  public MemeEmoji rejectDraft(RejectMemeEmojiDraftCommand command, Instant now) {
    // 1) draft 반려 요청 파라미터를 먼저 검증
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);
    // 2) 반려 플래그를 먼저 남겨 이후 승인으로 뒤집히지 않게 처리
    return updateRejection(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        true);
  }

  @Override
  public MemeEmoji create(CreateMemeEmojiCommand command, Instant now) {
    // 1) final 승인 대기 전환에 필요한 id/owner/status를 먼저 검증
    validator.validateId(command.getId());
    validator.validateOwnerSub(command.getOwnerSub());
    validator.validateStatus(command.getFromStatus());

    // 2) owner와 이전 상태 조건을 포함한 key/변경 값을 구성
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_OWNER_SUB, stringAttr(command.getOwnerSub()));
    values.put(MemeEmojiDdbConstants.VALUE_FROM_STATUS, stringAttr(command.getFromStatus().getCode()));
    values.put(MemeEmojiDdbConstants.VALUE_FINAL_PENDING, stringAttr(MemeEmojiDdbConstants.STATUS_FINAL_PENDING));
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, stringAttr(now.toString()));
    values.put(MemeEmojiDdbConstants.VALUE_NULL, nullAttr());
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));

    // 3) APPROVED 상태이면서 owner가 맞는 경우에만 FINAL_PENDING으로 전환
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(MemeEmojiDdbConstants.CREATE_MEME_EMOJI)
        .conditionExpression(MemeEmojiDdbConstants.CONDITION_CREATE_MEME_EMOJI)
        .expressionAttributeNames(MemeEmojiDdbConstants.CREATE_EXPRESSION_ATTRIBUTE_NAMES)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  @Override
  public MemeEmoji approveFinal(ApproveMemeEmojiFinalCommand command, Instant now) {
    // 1) final 승인 요청 파라미터를 먼저 검증
    validator.validateApprove(command.getId(), command.getFromStatus(), command.getToStatus(), now);
    // 2) 승인 주체별 승인 플래그와 조건식을 기준으로 원자적 update를 수행
    return updateApproval(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getToStatus().getCode(),
        now,
        false);
  }

  @Override
  public MemeEmoji rejectFinal(RejectMemeEmojiFinalCommand command, Instant now) {
    // 1) final 반려 요청 파라미터를 먼저 검증
    validator.validateReject(command.getId(), command.getFromStatus(), command.getReason(), now);
    // 2) 반려 플래그를 먼저 남겨 이후 승인으로 뒤집히지 않게 처리
    return updateRejection(
        command.getId(),
        command.getActor(),
        command.getFromStatus().getCode(),
        command.getReason(),
        now,
        false);
  }

  private MemeEmoji updateApproval(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String toStatus,
      Instant now,
      boolean isDraftStage) {
    // 1) 단계와 승인 주체를 기준으로 update 식과 조건식을 선택
    String updateExpression = resolveApproveUpdateExpression(actor, isDraftStage);
    String conditionExpression = resolveApproveConditionExpression(actor, isDraftStage);
    // 2) 공통 key/값과 상태 전이 값을 구성
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values = buildApproveValues(fromStatus, toStatus, now);
    // 3) 이미 반려됐거나 같은 주체가 중복 승인한 경우를 조건식으로 차단한 뒤 갱신
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(updateExpression)
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(MemeEmojiDdbConstants.APPROVE_REJECT_COMMON_NAMES)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();
    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private MemeEmoji updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String reason,
      Instant now,
      boolean isDraftStage) {
    // 1) 단계와 반려 주체가 유효한지 먼저 확인
    validateRejectActor(actor, isDraftStage);
    // 2) 공통 key/값과 반려 값을 구성
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values = buildRejectValues(fromStatus, reason, now);
    // 3) 아직 반려되지 않은 경우에만 REJECTED 전이를 원자적으로 수행
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(key)
        .updateExpression(isDraftStage ? UPDATE_REJECT_DRAFT : UPDATE_REJECT_FINAL)
        .conditionExpression(isDraftStage ? CONDITION_DRAFT_REJECT : CONDITION_FINAL_REJECT)
        .expressionAttributeNames(MemeEmojiDdbConstants.APPROVE_REJECT_COMMON_NAMES)
        .expressionAttributeValues(values)
        .returnValues(ReturnValue.ALL_NEW)
        .build();
    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private String resolveApproveUpdateExpression(MemeEmojiApprovalActor actor, boolean isDraftStage) {
    if (isDraftStage) {
      if (MemeEmojiApprovalActor.ADMIN.equals(actor)) return UPDATE_APPROVE_DRAFT_BY_ADMIN;
      if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) return UPDATE_APPROVE_DRAFT_BY_ILLUSTRATOR;
      throw new IllegalStateException("Unsupported draft approval actor.");
    }
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) return UPDATE_APPROVE_FINAL_BY_ADMIN;
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) return UPDATE_APPROVE_FINAL_BY_OWNER;
    throw new IllegalStateException("Unsupported final approval actor.");
  }

  private String resolveApproveConditionExpression(MemeEmojiApprovalActor actor, boolean isDraftStage) {
    if (isDraftStage) {
      if (MemeEmojiApprovalActor.ADMIN.equals(actor)) return CONDITION_DRAFT_APPROVE_BY_ADMIN;
      if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) return CONDITION_DRAFT_APPROVE_BY_ILLUSTRATOR;
      throw new IllegalStateException("Unsupported draft approval actor.");
    }
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) return CONDITION_FINAL_APPROVE_BY_ADMIN;
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) return CONDITION_FINAL_APPROVE_BY_OWNER;
    throw new IllegalStateException("Unsupported final approval actor.");
  }

  private void validateRejectActor(MemeEmojiApprovalActor actor, boolean isDraftStage) {
    if (isDraftStage) {
      if (MemeEmojiApprovalActor.ADMIN.equals(actor) || MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
        return;
      }
      throw new IllegalStateException("Unsupported draft reject actor.");
    }
    if (MemeEmojiApprovalActor.ADMIN.equals(actor) || MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return;
    }
    throw new IllegalStateException("Unsupported final reject actor.");
  }

  private Map<String, AttributeValue> buildKey(String id) {
    return Map.of(MemeEmojiDdbConstants.FIELD_ID, stringAttr(id));
  }

  private Map<String, AttributeValue> buildApproveValues(String fromStatus, String toStatus, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_FROM_STATUS, stringAttr(fromStatus));
    values.put(MemeEmojiDdbConstants.VALUE_TO_STATUS, stringAttr(toStatus));
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_TRUE, boolAttr(true));
    values.put(MemeEmojiDdbConstants.VALUE_NULL, nullAttr());
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, stringAttr(now.toString()));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));
    return values;
  }

  private Map<String, AttributeValue> buildRejectValues(String fromStatus, String reason, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(MemeEmojiDdbConstants.VALUE_FROM_STATUS, stringAttr(fromStatus));
    values.put(MemeEmojiDdbConstants.VALUE_REJECTED, stringAttr(MemeEmojiDdbConstants.STATUS_REJECTED));
    values.put(MemeEmojiDdbConstants.VALUE_REASON, stringAttr(reason));
    values.put(MemeEmojiDdbConstants.VALUE_FALSE, boolAttr(false));
    values.put(MemeEmojiDdbConstants.VALUE_TRUE, boolAttr(true));
    values.put(MemeEmojiDdbConstants.VALUE_UPDATED_AT, stringAttr(now.toString()));
    values.put(MemeEmojiDdbConstants.VALUE_VER_INC, numberAttr(1));
    return values;
  }

  private MemeEmoji toDomain(UpdateItemResponse response) {
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }

  private AttributeValue stringAttr(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private AttributeValue boolAttr(boolean value) {
    return AttributeValue.builder().bool(value).build();
  }

  private AttributeValue nullAttr() {
    return AttributeValue.builder().nul(true).build();
  }

  private AttributeValue numberAttr(Number value) {
    return AttributeValue.builder().n(String.valueOf(value)).build();
  }
}
