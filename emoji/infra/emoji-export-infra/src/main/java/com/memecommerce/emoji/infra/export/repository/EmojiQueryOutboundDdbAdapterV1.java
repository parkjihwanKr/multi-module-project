package com.memecommerce.emoji.infra.export.repository;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.constants.EmojiDdbTokens;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import com.memecommerce.emoji.infra.export.validator.EmojiQueryOutboundValidator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

public class EmojiQueryOutboundDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final EmojiQueryOutboundValidator validator;

  public EmojiQueryOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      EmojiQueryOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<EmojiPack> findById(String id) {
    // 1) 단건 조회 대상 ID 검증
    validator.validateId(id);

    // 2) DynamoDB 단건 조회 Key 생성
    Map<String, AttributeValue> key = Map.of(
        EmojiDdbSchema.FIELD_ID, AttributeValue.builder().s(id).build());

    GetItemResponse response;
    try {
      // 3) PK 기반으로 이모지 팩 단건 조회
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(table)
              .key(key)
              .build());
    } catch (DynamoDbException ddbException) {
      // 4) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
    }

    // 5) 조회 결과가 없으면 Optional.empty 반환
    if (response.item() == null || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 6) 조회된 Item을 도메인 객체로 변환
    return Optional.of(EmojiItemMapper.toDomain(response.item()));
  }


  public Map<String, EmojiPack> findByIds(Set<String> ids) {
    // 1) 다건 조회 대상 ID 목록 검증
    validator.validateFindByIds(ids);

    // 2) 조회 대상이 없으면 빈 Map 반환
    if (ids == null || ids.isEmpty()) {
      return Map.of();
    }

    Map<String, EmojiPack> result = new HashMap<>();

    // 3) 유효한 ID만 DynamoDB BatchGet Key 목록으로 변환
    List<Map<String, AttributeValue>> keys = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .map(id -> Map.of(EmojiDdbSchema.FIELD_ID, AttributeValue.builder().s(id).build()))
        .toList();

    // 4) DynamoDB BatchGet 제한에 맞춰 100개 단위로 분할 조회
    for (int offset = 0; offset < keys.size(); offset += 100) {
      List<Map<String, AttributeValue>> chunk =
          keys.subList(offset, Math.min(offset + 100, keys.size()));

      // 5) 조회된 이모지 팩을 ID 기준 Map으로 적재
      batchGet(chunk).forEach(emoji -> result.put(emoji.getId(), emoji));
    }

    // 6) 조회 결과 반환
    return result;
  }


  public Map<String, EmojiPack> findActivePacksByImageIds(Set<String> ids) {
    validator.validateFindByIds(ids);
    if (ids == null || ids.isEmpty()) return Map.of();

    Set<String> targetIds = ids.stream()
        .filter(id -> id != null && !id.isBlank())
        .collect(java.util.stream.Collectors.toSet());
    if (targetIds.isEmpty()) return Map.of();

    Map<String, EmojiPack> result = new HashMap<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(table)
          .indexName(EmojiDdbSchema.INDEX_ALL_BY_CREATED_AT)
          .keyConditionExpression(EmojiDdbTokens.NAME_STATUS + " = " + EmojiDdbTokens.VALUE_STATUS)
          .filterExpression(EmojiDdbTokens.NAME_IS_DELETED + " = " + EmojiDdbTokens.VALUE_IS_DELETED)
          .projectionExpression(createImageLookupProjectionExpression())
          .expressionAttributeNames(createImageLookupExpressionAttributeNames())
          .expressionAttributeValues(Map.of(
              EmojiDdbTokens.VALUE_STATUS, AttributeValue.builder()
                  .s(EmojiPackStatus.ACTIVE.getCode())
                  .build(),
              EmojiDdbTokens.VALUE_IS_DELETED, AttributeValue.builder()
                  .bool(false)
                  .build()));

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        builder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response;
      try {
        // 1) ACTIVE 파티션만 조회하고, pack 내부 이미지 목록에서 요청 image id를 찾는다.
        response = dynamoDbClient.query(builder.build());
      } catch (DynamoDbException ddbException) {
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      for (Map<String, AttributeValue> item : response.items()) {
        EmojiPack emojiPack = EmojiItemMapper.toDomain(item);
        for (EmojiImageRef imageRef : safeImageRefs(emojiPack)) {
          if (targetIds.contains(imageRef.getId())) {
            result.put(imageRef.getId(), emojiPack);
          }
        }
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (result.size() < targetIds.size()
        && exclusiveStartKey != null
        && !exclusiveStartKey.isEmpty());

    return result;
  }

  private List<EmojiPack> batchGet(List<Map<String, AttributeValue>> keys) {
    // 1) 조회 Key가 없으면 빈 목록 반환
    if (keys == null || keys.isEmpty()) {
      return List.of();
    }

    // 2) BatchGet 요청 테이블과 Key 목록 구성
    Map<String, KeysAndAttributes> requestItems =
        Map.of(table, KeysAndAttributes.builder().keys(keys).build());

    BatchGetItemResponse response;
    List<EmojiPack> result = new java.util.ArrayList<>();

    do {
      try {
        // 3) DynamoDB BatchGet 요청 실행
        response = dynamoDbClient.batchGetItem(
            BatchGetItemRequest.builder().requestItems(requestItems).build());
      } catch (DynamoDbException ddbException) {
        // 4) DynamoDB 처리 실패를 도메인 예외로 변환
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      // 5) 조회된 Item을 도메인 객체로 변환 후 결과 목록에 추가
      response.responses().getOrDefault(table, List.of()).stream()
          .map(EmojiItemMapper::toDomain)
          .forEach(result::add);

      // 6) 미처리 Key가 있으면 다음 루프에서 재시도
      requestItems = response.unprocessedKeys();
    } while (requestItems != null && !requestItems.isEmpty());

    // 7) BatchGet 최종 결과 반환
    return result;
  }

  public int getMyEmojiTotalCount(String ownerSub) {
    validator.validateOwnerSub(ownerSub);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(EmojiDdbTokens.VALUE_OWNER_SUB, AttributeValue.builder()
        .s(ownerSub)
        .build());
    values.put(EmojiDdbTokens.VALUE_IS_DELETED, AttributeValue.builder()
        .bool(false)
        .build());

    Map<String, AttributeValue> exclusiveStartKey = null;
    int totalCount = 0;

    do {
      QueryRequest.Builder builder = QueryRequest.builder()
          .tableName(table)
          .indexName(EmojiDdbSchema.INDEX_OWNER_BY_CREATED_AT)
          .keyConditionExpression(EmojiDdbTokens.NAME_OWNER_SUB + " = " + EmojiDdbTokens.VALUE_OWNER_SUB)
          .filterExpression(EmojiDdbTokens.NAME_IS_DELETED + " = " + EmojiDdbTokens.VALUE_IS_DELETED)
          .expressionAttributeNames(Map.of(
              EmojiDdbTokens.NAME_OWNER_SUB, EmojiDdbSchema.FIELD_OWNER_SUB,
              EmojiDdbTokens.NAME_IS_DELETED, EmojiDdbSchema.FIELD_IS_DELETED))
          .expressionAttributeValues(values)
          .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        builder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response;
      try {
        response = dynamoDbClient.query(builder.build());
      } catch (DynamoDbException ddbException) {
        throw new EmojiCustomException(EmojiExceptionCode.DDB_ERROR);
      }

      totalCount += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return totalCount;
  }

  private String createImageLookupProjectionExpression() {
    return EmojiDdbTokens.NAME_ID + ", "
        + EmojiDdbTokens.NAME_NAME + ", "
        + EmojiDdbTokens.NAME_DESCRIPTION + ", "
        + EmojiDdbTokens.NAME_OWNER_SUB + ", "
        + EmojiDdbTokens.NAME_STATUS + ", "
        + EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY + ", "
        + EmojiDdbTokens.NAME_CREATED_AT + ", "
        + EmojiDdbTokens.NAME_UPDATED_AT + ", "
        + EmojiDdbTokens.NAME_IS_DELETED + ", "
        + EmojiDdbTokens.NAME_VER + ", "
        + EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS;
  }

  private Map<String, String> createImageLookupExpressionAttributeNames() {
    Map<String, String> names = new HashMap<>();
    names.put(EmojiDdbTokens.NAME_ID, EmojiDdbSchema.FIELD_ID);
    names.put(EmojiDdbTokens.NAME_NAME, EmojiDdbSchema.FIELD_NAME);
    names.put(EmojiDdbTokens.NAME_DESCRIPTION, EmojiDdbSchema.FIELD_DESCRIPTION);
    names.put(EmojiDdbTokens.NAME_OWNER_SUB, EmojiDdbSchema.FIELD_OWNER_SUB);
    names.put(EmojiDdbTokens.NAME_STATUS, EmojiDdbSchema.FIELD_STATUS);
    names.put(EmojiDdbTokens.NAME_PRIMARY_IMAGE_KEY, EmojiDdbSchema.FIELD_PRIMARY_IMAGE_KEY);
    names.put(EmojiDdbTokens.NAME_CREATED_AT, EmojiDdbSchema.FIELD_CREATED_AT);
    names.put(EmojiDdbTokens.NAME_UPDATED_AT, EmojiDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiDdbTokens.NAME_IS_DELETED, EmojiDdbSchema.FIELD_IS_DELETED);
    names.put(EmojiDdbTokens.NAME_VER, EmojiDdbSchema.FIELD_VER);
    names.put(EmojiDdbTokens.NAME_EMOJI_IMAGE_REFS, EmojiDdbSchema.FIELD_EMOJI_IMAGE_REFS);
    return names;
  }

  private List<EmojiImageRef> safeImageRefs(EmojiPack emojiPack) {
    if (emojiPack == null || emojiPack.getEmojiImageRefs() == null) return List.of();
    return emojiPack.getEmojiImageRefs();
  }
}
