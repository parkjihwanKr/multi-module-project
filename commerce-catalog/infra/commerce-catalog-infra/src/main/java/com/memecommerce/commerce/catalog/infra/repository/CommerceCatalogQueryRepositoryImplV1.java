package com.memecommerce.commerce.catalog.infra.repository;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.mapper.CommerceCatalogItemMapper;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class CommerceCatalogQueryRepositoryImplV1 implements CommerceCatalogQueryRepositoryV1 {

  private static final CommerceCatalogStatus DEFAULT_VISIBLE_STATUS = CommerceCatalogStatus.PUBLIC;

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
  public PageResult<CommerceCatalog> getEmojiItemSummaryPage(
      GetEmojiItemSummaryQuery query
  ) {
    validator.validateGetEmojiItemSummaryQuery(query);

    PageRequest pageRequest = query.getPageRequest() == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : query.getPageRequest();

    int size = pageRequest.clampSize(PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);

    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    try {
      QueryResponse response
          = dynamoDbClient.query(buildEmojiItemSummaryPageRequest(query, size, lastEvaluatedKey));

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

  private QueryRequest buildSummaryPageRequest(
      GetCommerceCatalogSummaryQuery query, int size, Map<String, AttributeValue> lastEvaluatedKey) {

    CommerceCatalogType type = query.getType() == null
        ? CommerceCatalogType.ALL
        : query.getType();

    QueryRequest.Builder builder =
        switch (type) {
          case ALL -> buildCatalogStatusSummaryPageRequest(
              CommerceCatalogType.ALL,
              size);

          case PRODUCT -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.PRODUCT,
              size);

          case EMOJI -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.EMOJI,
              size);

          case MEME_EMOJI -> buildSourceStatusSummaryPageRequest(
              CommerceCatalogSourceType.MEME_EMOJI,
              size);

          case EMOJI_ITEM -> buildCatalogStatusSummaryPageRequest(
              CommerceCatalogType.EMOJI_ITEM,
              size);
        };

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    return builder.build();
  }

  private QueryRequest buildEmojiItemSummaryPageRequest(
      GetEmojiItemSummaryQuery query,
      int size,
      Map<String, AttributeValue> lastEvaluatedKey
  ) {
    Map<String, String> names = new HashMap<>();
    names.putAll(CommerceCatalogDdbExpressions.namesForCatalogFields());

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        CommerceCatalogDdbExpressions.valueOwnerEmojiItemKey(),
        CommerceCatalogItemMapper.stringAttr(
            CommerceCatalog.ownerEmojiItemKeyOf(query.getSub())));

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_OWNER_EMOJI_ITEM_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbExpressions.conditionOwnerEmojiItemKeyEquals())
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
      CommerceCatalogType catalogType, int size) {
    Map<String, String> names = new HashMap<>();
    names.putAll(CommerceCatalogDdbExpressions.namesForCatalogFields());

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        CommerceCatalogDdbExpressions.valueCatalogStatus(),
        CommerceCatalogItemMapper.stringAttr(
            CommerceCatalog.catalogStatusOf(catalogType, DEFAULT_VISIBLE_STATUS)));

    return QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_CATALOG_STATUS_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbExpressions.conditionCatalogStatusEquals())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .scanIndexForward(false)
        .limit(size);
  }

  private QueryRequest.Builder buildSourceStatusSummaryPageRequest(
      CommerceCatalogSourceType sourceType,
      int size
  ) {
    Map<String, String> names = new HashMap<>();
    names.putAll(CommerceCatalogDdbExpressions.namesForCatalogFields());

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        CommerceCatalogDdbExpressions.valueSourceStatus(),
        CommerceCatalogItemMapper.stringAttr(
            CommerceCatalog.sourceStatusOf(sourceType, DEFAULT_VISIBLE_STATUS)));

    return QueryRequest.builder()
        .tableName(table)
        .indexName(CommerceCatalogDdbSchema.INDEX_SOURCE_STATUS_UPDATED_AT)
        .keyConditionExpression(CommerceCatalogDdbExpressions.conditionSourceStatusEquals())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .scanIndexForward(false)
        .limit(size);
  }
}
