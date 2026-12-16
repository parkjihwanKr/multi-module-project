package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogCategory;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.ddb.support.CommerceCatalogRepositorySupport;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbTokens;
import com.memecommerce.commerce.catalog.infra.mapper.CommerceCatalogItemMapper;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

public class CommerceCatalogQueryRepositoryImplV1 implements CommerceCatalogQueryRepositoryV1 {

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final CommerceCatalogValidator validator;

  public CommerceCatalogQueryRepositoryImplV1(
      String table,
      DynamoDbClient dynamoDbClient,
      CommerceCatalogValidator validator
  ) {
    this.table = CommerceCatalogRepositorySupport.requireTable(table);
    this.dynamoDbClient = CommerceCatalogRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public PageResult<CommerceCatalog> getSummaryPage(GetCommerceCatalogSummaryQuery query) {
    validator.validateGetSummaryQuery(query);

    PageRequest pageRequest = query.getPageRequest() == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : query.getPageRequest();

    int size = pageRequest.clampSize(PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);

    CommerceCatalogType type = query.getType() == null
        ? CommerceCatalogType.ALL
        : query.getType();
    List<CommerceCatalogStatus> statuses = query.getStatuses();
    CommerceCatalogStatus status = statuses.get(0);
    CommerceCatalogCategory category = query.getCategory() == null
        ? CommerceCatalogCategory.ALL
        : query.getCategory();

    if (category != CommerceCatalogCategory.ALL) {
      if (statuses.size() > 1) {
        throw new IllegalArgumentException("category 조회는 하나의 status만 지원합니다.");
      }
      return getCategorySummaryPage(query, type, status, category, pageRequest.getCursor(), size);
    }

    if (type == CommerceCatalogType.ALL) {
      if (statuses.size() > 1) {
        return getAllSummaryPageForStatuses(query, statuses, pageRequest.getCursor(), size);
      }
      return getAllSummaryPage(query, status, pageRequest.getCursor(), size);
    }

    if (statuses.size() > 1) {
      throw new IllegalArgumentException("특정 type 조회는 하나의 status만 지원합니다.");
    }

    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    try {
      QueryResponse response
          = dynamoDbClient.query(buildSummaryPageRequest(query, size, lastEvaluatedKey));

      List<CommerceCatalog> catalogs = response.items().stream()
          .map(CommerceCatalogItemMapper::toDomain)
          .filter(Objects::nonNull)
          .toList();

      String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());

      return PageResult.of(
          catalogs,
          nextCursor,
          nextCursor != null
      );
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  @Override
  public Optional<CommerceCatalog> findById(String id) {
    try {
      GetItemResponse response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(table)
              .key(CommerceCatalogRepositorySupport.pk(id))
              .consistentRead(true)
              .build());

      return response.hasItem()
          ? Optional.ofNullable(CommerceCatalogItemMapper.toDomain(response.item()))
          : Optional.empty();
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  @Override
  public boolean checkDuplicateName(String name) {
    Map<String, String> names = Map.of(
        CommerceCatalogDdbTokens.NAME_NAME,
        CommerceCatalogDdbSchema.FIELD_NAME);
    Map<String, AttributeValue> values = Map.of(
        CommerceCatalogDdbTokens.VALUE_NAME,
        CommerceCatalogItemMapper.stringAttr(name));

    try {
      QueryResponse response = dynamoDbClient.query(
          QueryRequest.builder()
              .tableName(table)
              .indexName(CommerceCatalogDdbSchema.INDEX_NAME_CREATED_AT)
              .keyConditionExpression(
                  CommerceCatalogDdbTokens.NAME_NAME + " = "
                      + CommerceCatalogDdbTokens.VALUE_NAME)
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .select(Select.COUNT)
              .limit(1)
              .build());
      return response.count() > 0;
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private PageResult<CommerceCatalog> getAllSummaryPage(
      GetCommerceCatalogSummaryQuery query,
      CommerceCatalogStatus status,
      String cursor,
      int size
  ) {
    Map<CommerceCatalogSourceType, Map<String, AttributeValue>> cursors =
        AllCatalogPageCursor.decode(cursor);
    Map<CommerceCatalogSourceType, AllCatalogCandidate> candidates =
        new EnumMap<>(CommerceCatalogSourceType.class);
    List<CommerceCatalog> catalogs = new ArrayList<>(size);

    try {
      while (catalogs.size() < size) {
        loadAllCandidates(query, status, cursors, candidates);
        AllCatalogCandidate next = candidates.entrySet().stream()
            .min(Map.Entry.comparingByValue(
                Comparator.comparing(
                    (AllCatalogCandidate candidate) -> candidate.catalog().getUpdatedAt(),
                    Comparator.nullsLast(Comparator.reverseOrder()))))
            .map(Map.Entry::getValue)
            .orElse(null);

        if (next == null) {
          break;
        }

        CommerceCatalogSourceType sourceType = next.catalog().getSourceType();
        catalogs.add(next.catalog());
        cursors.put(
            sourceType,
            next.nextKey() == null || next.nextKey().isEmpty() ? null : next.nextKey());
        candidates.remove(sourceType);
      }

      loadAllCandidates(query, status, cursors, candidates);
      boolean hasMore = !candidates.isEmpty();
      return PageResult.of(
          catalogs,
          hasMore ? AllCatalogPageCursor.encode(cursors) : null,
          hasMore);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  /**
   * 각 status의 GSI Query 결과를 한 페이지로 병합한다. DynamoDB Query의 partition key에는
   * IN 조건을 사용할 수 없으므로, (sourceType, status)별 cursor를 함께 보관한다.
   */
  private PageResult<CommerceCatalog> getAllSummaryPageForStatuses(
      GetCommerceCatalogSummaryQuery query,
      List<CommerceCatalogStatus> statuses,
      String cursor,
      int size
  ) {
    Map<AllCatalogStreamKey, Map<String, AttributeValue>> cursors =
        MultiStatusAllCatalogPageCursor.decode(cursor, statuses);
    Map<AllCatalogStreamKey, AllCatalogCandidate> candidates = new HashMap<>();
    List<CommerceCatalog> catalogs = new ArrayList<>(size);

    try {
      while (catalogs.size() < size) {
        loadAllCandidatesForStatuses(query, statuses, cursors, candidates);
        Map.Entry<AllCatalogStreamKey, AllCatalogCandidate> next = candidates.entrySet().stream()
            .min(Map.Entry.<AllCatalogStreamKey, AllCatalogCandidate>comparingByValue(
                Comparator.comparing(
                    (AllCatalogCandidate candidate) -> candidate.catalog().getUpdatedAt(),
                    Comparator.nullsLast(Comparator.reverseOrder())))
                .thenComparing(entry -> entry.getKey().sourceType().getCode())
                .thenComparing(entry -> entry.getKey().status().getCode()))
            .orElse(null);

        if (next == null) {
          break;
        }

        catalogs.add(next.getValue().catalog());
        Map<String, AttributeValue> nextKey = next.getValue().nextKey();
        cursors.put(next.getKey(), nextKey == null || nextKey.isEmpty() ? null : nextKey);
        candidates.remove(next.getKey());
      }

      loadAllCandidatesForStatuses(query, statuses, cursors, candidates);
      boolean hasMore = !candidates.isEmpty();
      return PageResult.of(
          catalogs,
          hasMore ? MultiStatusAllCatalogPageCursor.encode(cursors, statuses) : null,
          hasMore);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private PageResult<CommerceCatalog> getCategorySummaryPage(
      GetCommerceCatalogSummaryQuery query,
      CommerceCatalogType type,
      CommerceCatalogStatus status,
      CommerceCatalogCategory category,
      String cursor,
      int size
  ) {
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(cursor);

    try {
      QueryResponse response = dynamoDbClient.query(
          buildCategorySummaryPageRequest(query, type, status, category, size, lastEvaluatedKey));
      List<CommerceCatalog> catalogs = response.items().stream()
          .map(CommerceCatalogItemMapper::toDomain)
          .filter(Objects::nonNull)
          .toList();
      String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());
      return PageResult.of(catalogs, nextCursor, nextCursor != null);
    } catch (DynamoDbException exception) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.DDB_OPERATION_FAILED);
    }
  }

  private void loadAllCandidates(
      GetCommerceCatalogSummaryQuery query,
      CommerceCatalogStatus status,
      Map<CommerceCatalogSourceType, Map<String, AttributeValue>> cursors,
      Map<CommerceCatalogSourceType, AllCatalogCandidate> candidates
  ) {
    for (CommerceCatalogSourceType sourceType : CommerceCatalogSourceType.values()) {
      if (candidates.containsKey(sourceType)) {
        continue;
      }
      if (cursors.containsKey(sourceType) && cursors.get(sourceType) == null) {
        continue;
      }

      AllCatalogCandidate candidate = loadNextAllCandidate(
          sourceType, status, query.getTags(), query.isMine(), query.getSub(), cursors.get(sourceType));
      if (candidate != null) {
        candidates.put(sourceType, candidate);
      } else {
        cursors.put(sourceType, null);
      }
    }
  }

  private void loadAllCandidatesForStatuses(
      GetCommerceCatalogSummaryQuery query,
      List<CommerceCatalogStatus> statuses,
      Map<AllCatalogStreamKey, Map<String, AttributeValue>> cursors,
      Map<AllCatalogStreamKey, AllCatalogCandidate> candidates
  ) {
    for (CommerceCatalogSourceType sourceType : CommerceCatalogSourceType.values()) {
      for (CommerceCatalogStatus status : statuses) {
        AllCatalogStreamKey key = new AllCatalogStreamKey(sourceType, status);
        if (candidates.containsKey(key) || (cursors.containsKey(key) && cursors.get(key) == null)) {
          continue;
        }

        AllCatalogCandidate candidate = loadNextAllCandidate(
            sourceType, status, query.getTags(), query.isMine(), query.getSub(), cursors.get(key));
        if (candidate == null) {
          cursors.put(key, null);
        } else {
          candidates.put(key, candidate);
        }
      }
    }
  }

  private AllCatalogCandidate loadNextAllCandidate(
      CommerceCatalogSourceType sourceType,
      CommerceCatalogStatus status,
      List<CatalogTag> tags,
      boolean mine,
      String sub,
      Map<String, AttributeValue> cursor
  ) {
    Map<String, AttributeValue> startKey = cursor;
    while (true) {
      QueryRequest.Builder builder = buildSourceStatusSummaryPageRequest(
          sourceType, status, tags, mine, sub, 1);
      if (startKey != null && !startKey.isEmpty()) {
        builder.exclusiveStartKey(startKey);
      }

      QueryResponse response = dynamoDbClient.query(builder.build());
      List<CommerceCatalog> catalogs = response.items().stream()
          .map(CommerceCatalogItemMapper::toDomain)
          .filter(Objects::nonNull)
          .toList();
      if (!catalogs.isEmpty()) {
        return new AllCatalogCandidate(catalogs.get(0), response.lastEvaluatedKey());
      }

      startKey = response.lastEvaluatedKey();
      if (startKey == null || startKey.isEmpty()) {
        return null;
      }
    }
  }

  private QueryRequest buildSummaryPageRequest(
      GetCommerceCatalogSummaryQuery query, int size, Map<String, AttributeValue> lastEvaluatedKey) {

    CommerceCatalogType type = query.getType() == null
        ? CommerceCatalogType.ALL
        : query.getType();
    CommerceCatalogStatus status = query.getStatus() == null
        ? CommerceCatalogStatus.ON_SALE
        : query.getStatus();

    QueryRequest.Builder builder =
        switch (type) {
          case ALL -> throw new IllegalStateException("ALL type must use the merged catalog query.");

          case PRODUCT -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.PRODUCT,
              status,
              query.getTags(),
              query.isMine(),
              query.getSub(),
              size);

          case EMOJI -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.EMOJI,
              status,
              query.getTags(),
              query.isMine(),
              query.getSub(),
              size);

          case MEME_EMOJI -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.MEME_EMOJI,
              status,
              query.getTags(),
              query.isMine(),
              query.getSub(),
              size);

          case EMOJI_ITEM -> buildCatalogStatusSummaryPageRequest(
              CommerceCatalogType.EMOJI_ITEM,
              status,
              query.getTags(),
              query.isMine(),
              query.getSub(),
              size);
        };

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    return builder.build();
  }

  private QueryRequest buildCategorySummaryPageRequest(
      GetCommerceCatalogSummaryQuery query,
      CommerceCatalogType type,
      CommerceCatalogStatus status,
      CommerceCatalogCategory category,
      int size,
      Map<String, AttributeValue> lastEvaluatedKey
  ) {
    Map<String, String> names = new HashMap<>();
    Map<String, AttributeValue> values = new HashMap<>();
    names.put(CommerceCatalogDdbTokens.NAME_CATEGORY, CommerceCatalogDdbSchema.FIELD_CATEGORY);
    names.put(CommerceCatalogDdbTokens.NAME_STATUS, CommerceCatalogDdbSchema.FIELD_STATUS);
    values.put(CommerceCatalogDdbTokens.VALUE_CATEGORY,
        CommerceCatalogItemMapper.stringAttr(category.getCode()));
    values.put(CommerceCatalogDdbTokens.VALUE_STATUS,
        CommerceCatalogItemMapper.stringAttr(status.getCode()));

    StringBuilder filterExpression = new StringBuilder(
        CommerceCatalogDdbTokens.NAME_STATUS + " = " + CommerceCatalogDdbTokens.VALUE_STATUS);
    if (status == CommerceCatalogStatus.ON_SALE) {
      values.put(":temporary", CommerceCatalogItemMapper.stringAttr(CommerceCatalogStatus.TEMPORARILY_SOLD_OUT.getCode()));
      filterExpression = new StringBuilder("(" + filterExpression + " OR "
          + CommerceCatalogDdbTokens.NAME_STATUS + " = :temporary)");
    }
    addTypeFilter(names, values, filterExpression, type);
    addOwnerFilter(names, values, filterExpression, query.isMine(), query.getSub());
    addTagFilters(names, values, filterExpression, query.getTags());

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_CATEGORY_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbTokens.NAME_CATEGORY + " = "
            + CommerceCatalogDdbTokens.VALUE_CATEGORY)
        .filterExpression(filterExpression.toString())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .scanIndexForward(false)
        .limit(size);
    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }
    return builder.build();
  }

  private QueryRequest.Builder buildCatalogStatusSummaryPageRequest(
      CommerceCatalogType catalogType,
      CommerceCatalogStatus status,
      List<CatalogTag> tags,
      boolean mine,
      String sub,
      int size) {
    Map<String, String> names = new HashMap<>();
    names.put(CommerceCatalogDdbTokens.NAME_CATALOG_STATUS,
        CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
            CommerceCatalogDdbExpressions.valueCatalogStatus(),
        CommerceCatalogItemMapper.stringAttr(
            CommerceCatalog.catalogStatusOf(catalogType, status)));

    StringBuilder filterExpression = new StringBuilder();
    addOwnerFilter(names, values, filterExpression, mine, sub);
    addTagFilters(names, values, filterExpression, tags);

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_CATALOG_STATUS_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbExpressions.conditionCatalogStatusEquals())
        .scanIndexForward(false)
        .limit(size);
    if (!filterExpression.isEmpty()) {
      builder.filterExpression(filterExpression.toString());
    }

    return builder
        .expressionAttributeNames(names)
        .expressionAttributeValues(values);
  }

  private QueryRequest.Builder buildSourceStatusSummaryPageRequest(
      CommerceCatalogSourceType sourceType,
      CommerceCatalogStatus status,
      List<CatalogTag> tags,
      boolean mine,
      String sub,
      int size
  ) {
    Map<String, String> names = new HashMap<>();
    names.put(CommerceCatalogDdbTokens.NAME_SOURCE_STATUS,
        CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
            CommerceCatalogDdbExpressions.valueSourceStatus(),
        CommerceCatalogItemMapper.stringAttr(
            CommerceCatalog.sourceStatusOf(sourceType, status)));

    StringBuilder filterExpression = new StringBuilder();
    addOwnerFilter(names, values, filterExpression, mine, sub);
    addTagFilters(names, values, filterExpression, tags);

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_SOURCE_STATUS_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbExpressions.conditionSourceStatusEquals())
        .scanIndexForward(false)
        .limit(size);
    if (!filterExpression.isEmpty()) {
      builder.filterExpression(filterExpression.toString());
    }

    return builder
        .expressionAttributeNames(names)
        .expressionAttributeValues(values);
  }

  private static void addTypeFilter(
      Map<String, String> names,
      Map<String, AttributeValue> values,
      StringBuilder filterExpression,
      CommerceCatalogType type
  ) {
    switch (type) {
      case ALL -> { return; }
      case PRODUCT, EMOJI_ITEM -> {
        names.put(CommerceCatalogDdbTokens.NAME_CATALOG_TYPE,
            CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE);
        values.put(CommerceCatalogDdbTokens.VALUE_CATALOG_TYPE,
            CommerceCatalogItemMapper.stringAttr(type.getCode()));
        filterExpression.append(" AND ").append(CommerceCatalogDdbTokens.NAME_CATALOG_TYPE)
            .append(" = ").append(CommerceCatalogDdbTokens.VALUE_CATALOG_TYPE);
      }
      case EMOJI, MEME_EMOJI -> {
        names.put(CommerceCatalogDdbTokens.NAME_SOURCE_TYPE,
            CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE);
        values.put(CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE,
            CommerceCatalogItemMapper.stringAttr(
                type == CommerceCatalogType.EMOJI
                    ? CommerceCatalogSourceType.EMOJI.getCode()
                    : CommerceCatalogSourceType.MEME_EMOJI.getCode()));
        filterExpression.append(" AND ").append(CommerceCatalogDdbTokens.NAME_SOURCE_TYPE)
            .append(" = ").append(CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE);
      }
    }
  }

  private static void addOwnerFilter(
      Map<String, String> names,
      Map<String, AttributeValue> values,
      StringBuilder filterExpression,
      boolean mine,
      String sub
  ) {
    if (!mine) {
      return;
    }
    names.put(CommerceCatalogDdbTokens.NAME_OWNER_SUB, CommerceCatalogDdbSchema.FIELD_OWNER_SUB);
    values.put(":ownerSub", CommerceCatalogItemMapper.stringAttr(sub));
    appendAnd(filterExpression);
    filterExpression.append(CommerceCatalogDdbTokens.NAME_OWNER_SUB).append(" = :ownerSub");
  }

  private static void addTagFilters(
      Map<String, String> names,
      Map<String, AttributeValue> values,
      StringBuilder filterExpression,
      List<CatalogTag> tags
  ) {
    if (tags == null || tags.isEmpty()) {
      return;
    }

    names.put(CommerceCatalogDdbTokens.NAME_TAGS, CommerceCatalogDdbSchema.FIELD_TAGS);
    for (int index = 0; index < tags.size(); index++) {
      String valueToken = ":tag" + index;
      values.put(valueToken, CommerceCatalogItemMapper.stringAttr(tags.get(index).getCode()));
      appendAnd(filterExpression);
      filterExpression.append("contains(")
          .append(CommerceCatalogDdbTokens.NAME_TAGS)
          .append(", ")
          .append(valueToken)
          .append(')');
    }
  }

  private static void appendAnd(StringBuilder filterExpression) {
    if (!filterExpression.isEmpty()) {
      filterExpression.append(" AND ");
    }
  }

  private record AllCatalogCandidate(
      CommerceCatalog catalog,
      Map<String, AttributeValue> nextKey
  ) {
  }

  private record AllCatalogStreamKey(
      CommerceCatalogSourceType sourceType,
      CommerceCatalogStatus status
  ) {
  }

  private static final class AllCatalogPageCursor {

    private static final String PREFIX = "all";
    private static final int PART_COUNT = CommerceCatalogSourceType.values().length + 1;

    private AllCatalogPageCursor() {
    }

    private static Map<CommerceCatalogSourceType, Map<String, AttributeValue>> decode(String cursor) {
      Map<CommerceCatalogSourceType, Map<String, AttributeValue>> result =
          new EnumMap<>(CommerceCatalogSourceType.class);

      if (cursor == null || cursor.isBlank()) {
        return result;
      }

      String[] parts = cursor.split("\\.", -1);
      if (parts.length != PART_COUNT || !PREFIX.equals(parts[0])) {
        return result;
      }

      CommerceCatalogSourceType[] sourceTypes = CommerceCatalogSourceType.values();
      for (int index = 0; index < sourceTypes.length; index++) {
        String encoded = parts[index + 1];
        if ("-".equals(encoded)) {
          result.put(sourceTypes[index], null);
        } else if (!encoded.isBlank()) {
          result.put(sourceTypes[index], CursorCodec.decode(encoded));
        }
      }
      return result;
    }

    private static String encode(Map<CommerceCatalogSourceType, Map<String, AttributeValue>> cursors) {
      StringBuilder cursor = new StringBuilder(PREFIX);
      for (CommerceCatalogSourceType sourceType : CommerceCatalogSourceType.values()) {
        if (!cursors.containsKey(sourceType)) {
          cursor.append('.');
          continue;
        }

        Map<String, AttributeValue> key = cursors.get(sourceType);
        if (key == null || key.isEmpty()) {
          cursor.append(".-");
          continue;
        }

        cursor.append('.').append(CursorCodec.encode(key));
      }
      return cursor.toString();
    }
  }

  private static final class MultiStatusAllCatalogPageCursor {

    private static final String PREFIX = "all-status";

    private MultiStatusAllCatalogPageCursor() {
    }

    private static Map<AllCatalogStreamKey, Map<String, AttributeValue>> decode(
        String cursor,
        List<CommerceCatalogStatus> statuses
    ) {
      Map<AllCatalogStreamKey, Map<String, AttributeValue>> result = new HashMap<>();
      if (cursor == null || cursor.isBlank()) {
        return result;
      }

      String[] parts = cursor.split("\\.", -1);
      int expectedPartCount = 2 + CommerceCatalogSourceType.values().length * statuses.size();
      if (parts.length != expectedPartCount || !PREFIX.equals(parts[0])
          || !statusCodes(statuses).equals(parts[1])) {
        return result;
      }

      int index = 2;
      for (CommerceCatalogSourceType sourceType : CommerceCatalogSourceType.values()) {
        for (CommerceCatalogStatus status : statuses) {
          String encoded = parts[index++];
          if ("-".equals(encoded)) {
            result.put(new AllCatalogStreamKey(sourceType, status), null);
          } else if (!encoded.isBlank()) {
            result.put(new AllCatalogStreamKey(sourceType, status), CursorCodec.decode(encoded));
          }
        }
      }
      return result;
    }

    private static String encode(
        Map<AllCatalogStreamKey, Map<String, AttributeValue>> cursors,
        List<CommerceCatalogStatus> statuses
    ) {
      StringBuilder cursor = new StringBuilder(PREFIX).append('.').append(statusCodes(statuses));
      for (CommerceCatalogSourceType sourceType : CommerceCatalogSourceType.values()) {
        for (CommerceCatalogStatus status : statuses) {
          AllCatalogStreamKey streamKey = new AllCatalogStreamKey(sourceType, status);
          if (!cursors.containsKey(streamKey)) {
            cursor.append('.');
            continue;
          }
          Map<String, AttributeValue> key = cursors.get(streamKey);
          cursor.append('.').append(key == null || key.isEmpty() ? "-" : CursorCodec.encode(key));
        }
      }
      return cursor.toString();
    }

    private static String statusCodes(List<CommerceCatalogStatus> statuses) {
      return statuses.stream().map(CommerceCatalogStatus::getCode).collect(java.util.stream.Collectors.joining(","));
    }
  }
}
