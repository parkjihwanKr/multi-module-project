package com.memecommerce.commerce.catalog.infra.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

class CommerceCatalogItemMapperTest {

  @Test
  void includesStoredOwnerNicknameInSerializedDetailResponse() throws Exception {
    var item = Map.of(
        "id", AttributeValue.fromS("EMOJI#emoji-1"),
        "sourceId", AttributeValue.fromS("emoji-1"),
        "sourceType", AttributeValue.fromS("EMOJI"),
        "status", AttributeValue.fromS("ON_SALE"),
        "ownerNickname", AttributeValue.fromS("판매자냥"));

    var catalog = CommerceCatalogItemMapper.toDomain(item);
    var response = GetCommerceCatalogItemResponse.from(catalog, 0L);
    var mapper = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);
    var json = mapper.readTree(mapper.writeValueAsString(response));

    assertEquals("판매자냥", json.path("ownerNickname").asText());
    assertEquals("판매자냥", CommerceCatalogItemMapper.toItem(catalog).get("ownerNickname").s());
  }
}
