package com.memecommerce.memeemoji.infra.repository;

import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.APPROVE_REJECT_COMMON_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_CREATE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_PATCH_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_RESTORE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CONDITION_SOFT_DELETE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CREATE_EXPRESSION_ATTRIBUTE_NAMES;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.CREATE_MEME_EMOJI;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.FIELD_ID;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.PATCH_EXPRESSION_ATTRIBUTE_NAMES;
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
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_TO_STATUS;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_TRUE;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_UPDATED_AT;
import static com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbConstants.VALUE_VER_INC;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReason;
import com.memecommerce.memeemoji.infra.mapper.ApproveMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.CreateMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiRecordMapper;
import com.memecommerce.memeemoji.infra.mapper.MemeEmojiUpdateExpression;
import com.memecommerce.memeemoji.infra.mapper.RejectMemeEmojiItemMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
import java.time.Instant;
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
  public void createDraft(MemeEmoji memeEmoji) {
    // 1) 저장할 draft 엔티티를 먼저 검증
    validator.validateCreate(memeEmoji);

    // 2) domain 엔티티를 DynamoDB item으로 변환
    Map<String, AttributeValue> item = CreateMemeEmojiItemMapper.toItem(memeEmoji);

    // 3) 동일 id가 없을 때만 draft를 저장하도록 put 요청을 구성
    PutItemRequest putItemRequest =
        PutItemRequest.builder()
            .tableName(table)
            .item(item)
            .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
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

    // 3) 소유자이면서 삭제되지 않은 항목만 patch update를 수행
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
    validator.validateEmojiIllustrator(command.getEmojiIllustrator());
    validator.validateStatus(command.getFromStatus());

    // 2) owner와 이전 상태 조건을 포함한 key/변경 값을 구성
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

    // 3) APPROVED 상태이면서 owner가 맞는 경우에만 FINAL_PENDING으로 전환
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

  @Override
  public void softDelete(DeleteMemeEmojiCommand command, Instant now) {
    // 1) soft delete 요청 파라미터를 먼저 검증
    validator.validateSoftDelete(command.getId(), now);

    // 2) 삭제 대상 key와 변경 값을 구성
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_TRUE, MemeEmojiItemMapper.boolAttr(true));
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) 소유자이면서 아직 삭제되지 않은 항목만 soft delete 처리
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(SOFT_DELETE_MEME_EMOJI)
            .conditionExpression(CONDITION_SOFT_DELETE_MEME_EMOJI)
            .expressionAttributeNames(SOFT_DELETE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .build();

    // 4) soft delete update를 실제로 수행
    dynamoDbClient.updateItem(request);
  }

  @Override
  public void restore(DeleteMemeEmojiCommand command, Instant now) {
    // 1) restore 요청 파라미터를 먼저 검증
    validator.validateRestore(command.getId(), now);

    // 2) 복원 대상 key와 변경 값을 구성
    Map<String, AttributeValue> key = buildKey(command.getId());
    Map<String, AttributeValue> values = new java.util.HashMap<>();
    values.put(VALUE_TRUE, MemeEmojiItemMapper.boolAttr(true));
    values.put(VALUE_FALSE, MemeEmojiItemMapper.boolAttr(false));
    values.put(VALUE_UPDATED_AT, MemeEmojiItemMapper.instantAttr(now));
    values.put(VALUE_VER_INC, MemeEmojiItemMapper.numberAttr(1));

    // 3) 소유자이면서 이미 삭제된 항목만 restore 처리
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key)
            .updateExpression(RESTORE_MEME_EMOJI)
            .conditionExpression(CONDITION_RESTORE_MEME_EMOJI)
            .expressionAttributeNames(RESTORE_EXPRESSION_ATTRIBUTE_NAMES)
            .expressionAttributeValues(values)
            .build();

    // 4) restore update를 실제로 수행
    dynamoDbClient.updateItem(request);
  }

  private MemeEmoji updateApproval(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      String toStatus,
      Instant now,
      boolean isDraftStage) {
    // 1) 단계와 승인 주체를 기준으로 update 식과 조건식을 선택
    MemeEmojiUpdateExpression expression =
        ApproveMemeEmojiItemMapper.toExpression(actor, isDraftStage);

    // 2) 공통 key/값과 상태 전이 값을 구성
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        ApproveMemeEmojiItemMapper.toValues(fromStatus, toStatus, now);

    // 3) 이미 반려됐거나 같은 주체가 중복 승인한 경우를 조건식으로 차단한 뒤 갱신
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

    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private MemeEmoji updateRejection(
      String id,
      MemeEmojiApprovalActor actor,
      String fromStatus,
      MemeEmojiReason reason,
      Instant now,
      boolean isDraftStage) {
    // 1) 단계와 반려 주체가 유효한지 먼저 확인
    validator.validateRejectActor(actor, isDraftStage);

    MemeEmojiUpdateExpression expression = RejectMemeEmojiItemMapper.toExpression(isDraftStage);

    // 2) 공통 key/값과 반려 값을 구성
    Map<String, AttributeValue> key = buildKey(id);
    Map<String, AttributeValue> values =
        RejectMemeEmojiItemMapper.toValues(fromStatus, reason, now, isDraftStage);

    // 3) 아직 반려되지 않은 경우에만 REJECTED 전이를 원자적으로 수행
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

    // 4) 갱신된 최신 레코드를 domain 모델로 복원해서 반환
    return toDomain(dynamoDbClient.updateItem(request));
  }

  private Map<String, AttributeValue> buildKey(String id) {
    return Map.of(FIELD_ID, MemeEmojiItemMapper.stringAttr(id));
  }

  private MemeEmoji toDomain(UpdateItemResponse response) {
    return MemeEmojiRecordMapper.toDomain(response.attributes());
  }

}
