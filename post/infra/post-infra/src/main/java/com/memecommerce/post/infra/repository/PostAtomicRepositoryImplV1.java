package com.memecommerce.post.infra.repository;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.constant.PostDdbConstants;
import com.memecommerce.post.infra.mapper.PostItemMapper;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.repository.PostAtomicRepositoryV1;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PostAtomicRepositoryImplV1 implements PostAtomicRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PostValidator validator;

  public PostAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, PostValidator validator) {
    this.dynamoDbClient = PostRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PostRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void create(Post post) {
    // 1) Post 생성 요청 검증
    validator.validCreate(post);

    // 2) 동일 ID가 없는 경우에만 Post 신규 저장
    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PostItemMapper.toItem(post))
        .conditionExpression(PostDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      // 3) 이미 존재하는 Post이면 충돌 예외 처리
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDelete(SoftDeleteOrRestoreCommand command, Instant now) {
    // 1) SoftDelete 요청자와 처리 시간 검증
    validator.validSoftDeleteOrRestore(command, now);

    // 2) 작성자 본인의 삭제되지 않은 Post만 SoftDelete 처리
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(PostDdbConstants.SOFT_DELETE)
        .conditionExpression(PostDdbConstants.CONDITION_SOFT_DELETE)
        .expressionAttributeNames(softDeleteOrRestoreNames())
        .expressionAttributeValues(softDeleteValues(command, now))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      // 3) 소유자 불일치, 이미 삭제됨, 대상 없음은 충돌 예외 처리
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public void restore(SoftDeleteOrRestoreCommand command, Instant now) {
    // 1) Restore 요청자와 처리 시간 검증
    validator.validSoftDeleteOrRestore(command, now);

    // 2) 작성자 본인의 삭제된 Post만 Restore 처리
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(PostDdbConstants.RESTORE)
        .conditionExpression(PostDdbConstants.CONDITION_RESTORE)
        .expressionAttributeNames(softDeleteOrRestoreNames())
        .expressionAttributeValues(restoreValues(command, now))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      // 3) 소유자 불일치, 삭제 상태 불일치, 대상 없음은 충돌 예외 처리
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public Post patch(PatchPostCommand command, Instant now) {
    // 1) Patch 요청 값과 처리 시간 검증
    validator.validPatch(command, now);

    // 2) 작성자 본인의 삭제되지 않은 Post만 부분 수정
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(patchUpdateExpression(command))
        .conditionExpression(PostDdbConstants.CONDITION_UPDATE)
        .expressionAttributeNames(patchNames(command))
        .expressionAttributeValues(patchValues(command, now))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 수정된 최신 Post 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PostItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      // 4) 소유자 불일치, 삭제 상태, 대상 없음은 충돌 예외 처리
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  private Map<String, String> softDeleteOrRestoreNames() {
    // 1) SoftDelete/Restore 조건식과 수정식에 사용할 필드명 매핑
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_USER_SUB, PostDdbConstants.FIELD_USER_SUB);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_DELETED_AT, PostDdbConstants.FIELD_DELETED_AT);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    names.put(PostDdbConstants.NAME_VER, PostDdbConstants.FIELD_VER);
    return names;
  }

  private Map<String, AttributeValue> softDeleteValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    // 1) SoftDelete 공통 값 구성
    Map<String, AttributeValue> values = commonSoftDeleteOrRestoreValues(command, now);

    // 2) 삭제 상태 전환에 필요한 값 추가
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(true));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    return values;
  }

  private Map<String, AttributeValue> restoreValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    // 1) Restore 공통 값 구성
    Map<String, AttributeValue> values = commonSoftDeleteOrRestoreValues(command, now);

    // 2) 복원 상태 전환에 필요한 값 추가
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(true));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    return values;
  }

  private Map<String, AttributeValue> commonSoftDeleteOrRestoreValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    // 1) SoftDelete/Restore에서 공통으로 사용하는 조건 값 구성
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_USER_SUB, PostItemMapper.stringAttr(command.getSub()));
    values.put(PostDdbConstants.VALUE_NOW, PostItemMapper.instantEpochMillisAttr(now));
    values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));
    return values;
  }

  private String patchUpdateExpression(PatchPostCommand command) {
    // 1) SET/REMOVE 대상 필드 분리
    List<String> set = new ArrayList<>();
    List<String> remove = new ArrayList<>();

    // 2) 수정 시간은 Patch 요청마다 항상 갱신
    set.add(PostDdbConstants.NAME_UPDATED_AT + " = " + PostDdbConstants.VALUE_NOW);

    // 3) 기본 문자열 필드는 요청 값이 있을 때만 수정
    appendSetIfPresent(command.getTitle(), PostDdbConstants.NAME_TITLE, PostDdbConstants.VALUE_TITLE, set);
    appendSetIfPresent(command.getContent(), PostDdbConstants.NAME_CONTENT, PostDdbConstants.VALUE_CONTENT, set);
    appendSetIfPresent(command.getType(), PostDdbConstants.NAME_TYPE, PostDdbConstants.VALUE_TYPE, set);

    // 4) 접근 레벨은 요청 값이 있을 때만 수정
    if (command.getAccessLevel() != null) {
      set.add(PostDdbConstants.NAME_ACCESS_LEVEL + " = " + PostDdbConstants.VALUE_ACCESS_LEVEL);
    }

    // 5) 이미지 목록이 수정되면 대표 이미지도 함께 정리
    if (command.getImageKeyList() != null) {
      set.add(PostDdbConstants.NAME_IMAGE_KEY_LIST + " = " + PostDdbConstants.VALUE_IMAGE_KEY_LIST);
      if (command.getRepresentativeImageKey() == null) {
        remove.add(PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY);
      } else {
        set.add(
            PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY
                + " = "
                + PostDdbConstants.VALUE_REPRESENTATIVE_IMAGE_KEY);
      }
    }

    // 6) 고정 여부에 따라 고정 인덱스 필드 생성 또는 제거
    if (command.getPinned() != null) {
      set.add(PostDdbConstants.NAME_PINNED + " = " + PostDdbConstants.VALUE_PINNED);
      if (Boolean.TRUE.equals(command.getPinned())) {
        set.add(PostDdbConstants.NAME_FIXED_INDEX_KEY + " = " + PostDdbConstants.VALUE_FIXED_INDEX_KEY);
        set.add(PostDdbConstants.NAME_FIXED_UNTIL + " = " + PostDdbConstants.VALUE_FIXED_UNTIL);
      } else {
        remove.add(PostDdbConstants.NAME_FIXED_INDEX_KEY);
        remove.add(PostDdbConstants.NAME_FIXED_UNTIL);
      }
    }

    // 7) SET/REMOVE/ADD ver를 하나의 UpdateExpression으로 조립
    StringBuilder expression = new StringBuilder("SET ");
    expression.append(String.join(", ", set));
    if (!remove.isEmpty()) {
      expression.append(" REMOVE ").append(String.join(", ", remove));
    }
    expression.append(" ADD ")
        .append(PostDdbConstants.NAME_VER)
        .append(" ")
        .append(PostDdbConstants.VALUE_ONE);
    return expression.toString();
  }

  private Map<String, String> patchNames(PatchPostCommand command) {
    // 1) Patch 조건식에서 항상 사용하는 필드명 매핑
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_USER_SUB, PostDdbConstants.FIELD_USER_SUB);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    names.put(PostDdbConstants.NAME_VER, PostDdbConstants.FIELD_VER);

    // 2) 요청에 포함된 필드만 ExpressionAttributeNames에 추가
    if (command.getTitle() != null) {
      names.put(PostDdbConstants.NAME_TITLE, PostDdbConstants.FIELD_TITLE);
    }
    if (command.getContent() != null) {
      names.put(PostDdbConstants.NAME_CONTENT, PostDdbConstants.FIELD_CONTENT);
    }
    if (command.getType() != null) {
      names.put(PostDdbConstants.NAME_TYPE, PostDdbConstants.FIELD_TYPE);
    }
    if (command.getAccessLevel() != null) {
      names.put(PostDdbConstants.NAME_ACCESS_LEVEL, PostDdbConstants.FIELD_ACCESS_LEVEL);
    }
    if (command.getImageKeyList() != null) {
      names.put(PostDdbConstants.NAME_IMAGE_KEY_LIST, PostDdbConstants.FIELD_IMAGE_KEY_LIST);
      names.put(
          PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY,
          PostDdbConstants.FIELD_REPRESENTATIVE_IMAGE_KEY);
    }
    if (command.getPinned() != null) {
      names.put(PostDdbConstants.NAME_PINNED, PostDdbConstants.FIELD_PINNED);
      names.put(PostDdbConstants.NAME_FIXED_INDEX_KEY, PostDdbConstants.FIELD_FIXED_INDEX_KEY);
      names.put(PostDdbConstants.NAME_FIXED_UNTIL, PostDdbConstants.FIELD_FIXED_UNTIL);
    }
    return names;
  }

  private Map<String, AttributeValue> patchValues(PatchPostCommand command, Instant now) {
    // 1) Patch 조건식과 공통 수정 값 구성
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_USER_SUB, PostItemMapper.stringAttr(command.getUserSub()));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    values.put(PostDdbConstants.VALUE_NOW, PostItemMapper.instantEpochMillisAttr(now));
    values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));

    // 2) 요청에 포함된 문자열 필드 값만 추가
    putStringValue(command.getTitle(), PostDdbConstants.VALUE_TITLE, values);
    putStringValue(command.getContent(), PostDdbConstants.VALUE_CONTENT, values);
    putStringValue(command.getType(), PostDdbConstants.VALUE_TYPE, values);

    // 3) 접근 레벨은 저장 코드 값으로 변환
    if (command.getAccessLevel() != null)
      values.put(
          PostDdbConstants.VALUE_ACCESS_LEVEL,
          PostItemMapper.stringAttr(command.getAccessLevel().getCode()));

    // 4) 이미지 목록과 대표 이미지 값을 함께 구성
    if (command.getImageKeyList() != null) {
      values.put(
          PostDdbConstants.VALUE_IMAGE_KEY_LIST,
          PostItemMapper.stringListAttr(command.getImageKeyList()));
      putStringValue(
          command.getRepresentativeImageKey(),
          PostDdbConstants.VALUE_REPRESENTATIVE_IMAGE_KEY,
          values);
    }

    // 5) 고정 상태에 따라 고정 인덱스와 만료 시간을 구성
    if (command.getPinned() != null) {
      values.put(PostDdbConstants.VALUE_PINNED, PostItemMapper.boolAttr(command.getPinned()));
      if (Boolean.TRUE.equals(command.getPinned())) {
        values.put(
            PostDdbConstants.VALUE_FIXED_INDEX_KEY,
            PostItemMapper.stringAttr(PostDdbConstants.FIXED_INDEX_KEY_VALUE));
        values.put(
            PostDdbConstants.VALUE_FIXED_UNTIL,
            PostItemMapper.instantEpochMillisAttr(now.plus(14, ChronoUnit.DAYS)));
      }
    }
    return values;
  }

  private static void appendSetIfPresent(
      String value, String name, String placeholder, List<String> set) {
    // 1) 값이 있는 문자열 필드만 SET 절에 추가
    if (value != null) set.add(name + " = " + placeholder);
  }

  private static void putStringValue(
      String value, String placeholder, Map<String, AttributeValue> values) {
    // 1) 값이 있는 문자열 필드만 AttributeValue로 변환
    if (value != null) values.put(placeholder, PostItemMapper.stringAttr(value));
  }
}