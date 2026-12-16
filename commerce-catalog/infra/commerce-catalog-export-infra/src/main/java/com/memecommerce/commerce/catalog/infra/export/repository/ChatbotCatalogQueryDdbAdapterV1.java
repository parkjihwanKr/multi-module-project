package com.memecommerce.commerce.catalog.infra.export.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.infra.export.schema.ChatbotCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.export.constants.ChatbotCatalogDdbTokens;
import com.memecommerce.commerce.catalog.infra.export.constants.ChatbotCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class ChatbotCatalogQueryDdbAdapterV1 {
  private final DynamoDbClient client;
  private final String table;
  public ChatbotCatalogQueryDdbAdapterV1(DynamoDbClient client, String table) {
    this.client = client;
    this.table = table;
  }

  public Optional<ChatbotCatalogSnapshot> getPublicCandidate(GetChatbotCatalogQuery query) {
    String catalogId = query.getCatalogId();
    // 1) 색인 후보의 카탈로그 ID로 원본 테이블을 일관 읽기해 최신 카드 필드만 가져온다.
    // 이름이나 판매 상태가 인덱스 작성 이후 변경된 경우 현재 테이블의 값을 기준으로 검증한다.
    Map<String, AttributeValue> item = client.getItem(builder -> builder.tableName(table)
        .key(Map.of(ChatbotCatalogDdbSchema.ID.getField(), AttributeValue.fromS(catalogId))).consistentRead(true)
        .projectionExpression(ChatbotCatalogDdbExpressions.PROJECTION_CANDIDATE)
        .expressionAttributeNames(ChatbotCatalogDdbTokens.names())).item();
    // 2) 제목 검색과 챗봇은 판매 중·판매 예정이며 검색이 허용된 상품만 후보로 사용한다.
    if (item.isEmpty() || !(CommerceCatalogStatus.ON_SALE.getCode().equals(text(item, ChatbotCatalogDdbSchema.STATUS.getField()))
        || CommerceCatalogStatus.COMING_SOON.getCode().equals(text(item, ChatbotCatalogDdbSchema.STATUS.getField())))
        || !Boolean.TRUE.equals(item.getOrDefault(ChatbotCatalogDdbSchema.SEARCHABLE.getField(), AttributeValue.fromBool(false)).bool()))
      return Optional.empty();
    // 3) 상세 화면 연결과 응답에 필요한 원본 상품 ID·이름·가격이 있는 후보만 반환한다.
    String type = text(item, ChatbotCatalogDdbSchema.SOURCE_TYPE.getField());
    if (!List.of("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM").contains(type)) return Optional.empty();
    String price = item.containsKey(ChatbotCatalogDdbSchema.PRICE.getField()) ? item.get(ChatbotCatalogDdbSchema.PRICE.getField()).n() : null;
    if (price == null || text(item, ChatbotCatalogDdbSchema.SOURCE_ID.getField()).isBlank() || text(item, ChatbotCatalogDdbSchema.NAME.getField()).isBlank()) return Optional.empty();
    return Optional.of(new ChatbotCatalogSnapshot(catalogId, text(item, ChatbotCatalogDdbSchema.SOURCE_ID.getField()), type, text(item, ChatbotCatalogDdbSchema.NAME.getField()),
        text(item, ChatbotCatalogDdbSchema.DESCRIPTION.getField()), price, text(item, ChatbotCatalogDdbSchema.THUMBNAIL_IMAGE_KEY.getField()), text(item, ChatbotCatalogDdbSchema.CATEGORY.getField()), text(item, ChatbotCatalogDdbSchema.STATUS.getField()), true,
        values(item, ChatbotCatalogDdbSchema.TAGS.getField()), values(item, ChatbotCatalogDdbSchema.COLOR.getField()), values(item, ChatbotCatalogDdbSchema.SIZE.getField()),
        item.containsKey("searchBoostScore") ? Long.valueOf(item.get("searchBoostScore").n()) : 0L));
  }

  private static String text(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null || value.s() == null ? "" : value.s();
  }

  private static List<String> values(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null) return List.of();
    if (value.hasSs()) return List.copyOf(value.ss());
    if (value.hasL()) return value.l().stream().map(AttributeValue::s).filter(Objects::nonNull).toList();
    return value.s() == null ? List.of() : List.of(value.s());
  }
}

