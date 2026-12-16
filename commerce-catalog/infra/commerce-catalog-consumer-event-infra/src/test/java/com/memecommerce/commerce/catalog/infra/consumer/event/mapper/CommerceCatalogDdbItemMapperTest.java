package com.memecommerce.commerce.catalog.infra.consumer.event.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.infra.consumer.event.repository.CommerceCatalogConsumerEventDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.service.CommerceCatalogConsumerEventServiceImplV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.validator.CommerceCatalogConsumerEventDdbValidator;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogSearchText;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

class CommerceCatalogDdbItemMapperTest {

  @Test
  void createAndPatchKeepTheSameSearchNameKeyAndBindItsUpdateExpression() {
    var command =
        optionCommand("PRODUCT", "PRODUCT", "RED", "S").toBuilder().name("ＣＡＴ 키링-12").build();
    String expected = CatalogSearchText.nameKey("cat키링12");
    assertEquals(
        expected, CommerceCatalogDdbItemMapper.toCreateItem(command).get("searchNameKey").s());
    assertEquals(
        expected, CommerceCatalogDdbItemMapper.toPatchValues(command).get(":searchNameKey").s());
    assertEquals(
        "#searchNameKey", CommerceCatalogDdbExpressions.nameOfCatalogField("searchNameKey"));
    var client = mock(DynamoDbClient.class);
    var validator = mock(CommerceCatalogConsumerEventDdbValidator.class);
    var adapter =
        new CommerceCatalogConsumerEventDdbAdapterV1("catalog", "outbox", client, validator);
    adapter.update(command);
    var request = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(client).updateItem(request.capture());
    assertEquals(
        "searchNameKey", request.getValue().expressionAttributeNames().get("#searchNameKey"));
    assertEquals(
        expected, request.getValue().expressionAttributeValues().get(":searchNameKey").s());
  }

  @Test
  void defaultAndMeasuredOptionsSurviveCatalogStorage() {
    for (String size :
        java.util.List.of(
            "ONE_SIZE",
            "RING_12",
            "WAIST_28_IN",
            "LENGTH_40_CM",
            "DIMENSIONS_300X200X100_MM",
            "A5")) {
      var command = optionCommand("PRODUCT", "PRODUCT", "DEFAULT", size);
      var item = CommerceCatalogDdbItemMapper.toCreateItem(command);
      assertEquals(
          java.util.List.of("DEFAULT"),
          item.get("color").l().stream().map(AttributeValue::s).toList());
      assertEquals(
          java.util.List.of(size),
          CommerceCatalogDdbItemMapper.toDomain(item).getSize().stream()
              .map(value -> value.getCode())
              .toList());
      assertEquals(
          item.get("size"), CommerceCatalogDdbItemMapper.toPatchValues(command).get(":size"));
    }
  }

  @Test
  void digitalCatalogDiscardsDisplayOnlyBlackAndMediumOptions() {
    for (String source : java.util.List.of("EMOJI", "MEME_EMOJI")) {
      var command = optionCommand(source, "EMOJI_ITEM", "BLACK", "M");
      var item = CommerceCatalogDdbItemMapper.toCreateItem(command);
      assertEquals(java.util.List.of(), item.get("color").l());
      assertEquals(java.util.List.of(), item.get("size").l());
      assertEquals(
          java.util.List.of(),
          CommerceCatalogDdbItemMapper.toPatchValues(command).get(":color").l());
      var catalog = CommerceCatalogDdbItemMapper.toDomain(item);
      assertEquals(java.util.List.of(), catalog.getColor());
      assertEquals(
          java.util.List.of(), CommerceCatalogDdbItemMapper.toItem(catalog).get("size").l());
    }
  }

  @Test
  void catalogOwnsSearchControlsInsteadOfSourcePayload() {
    var command = optionCommand("PRODUCT", "PRODUCT", "RED", "S").toBuilder()
        .searchable(false).searchBoostScore(999L).build();
    var item = CommerceCatalogDdbItemMapper.toCreateItem(command);
    org.junit.jupiter.api.Assertions.assertTrue(item.get("searchable").bool());
    assertEquals("0", item.get("searchBoostScore").n());
    var catalog = CommerceCatalogDdbItemMapper.toDomain(item).toBuilder().searchBoostScore(25L).build();
    assertEquals("25", CommerceCatalogDdbItemMapper.toItem(catalog).get("searchBoostScore").n());
    org.junit.jupiter.api.Assertions.assertTrue(CommerceCatalogDdbExpressions.updatePatchCatalogFields().contains("if_not_exists(#searchable"));
    org.junit.jupiter.api.Assertions.assertFalse(CommerceCatalogDdbExpressions.updatePatchCatalogFields().contains("searchBoostScore"));
  }

  @Test
  void sourceUpdateAcknowledgesPolicyViolationWithoutReopeningCatalog() {
    var command = optionCommand("PRODUCT", "PRODUCT", "RED", "S");
    var client = mock(DynamoDbClient.class);
    org.mockito.Mockito.when(client.updateItem(org.mockito.ArgumentMatchers.any(UpdateItemRequest.class)))
        .thenThrow(software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException.builder().message("blocked").build());
    org.mockito.Mockito.when(client.getItem(org.mockito.ArgumentMatchers.any(software.amazon.awssdk.services.dynamodb.model.GetItemRequest.class)))
        .thenReturn(software.amazon.awssdk.services.dynamodb.model.GetItemResponse.builder().item(Map.of(
            "sourceId", AttributeValue.fromS(command.getId()),
            "sourceType", AttributeValue.fromS(command.getSourceType()),
            "status", AttributeValue.fromS("POLICY_VIOLATION"))).build());
    var adapter = new CommerceCatalogConsumerEventDdbAdapterV1("catalog", "outbox", client, mock(CommerceCatalogConsumerEventDdbValidator.class));
    org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> adapter.update(command));
    var request = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(client).updateItem(request.capture());
    org.junit.jupiter.api.Assertions.assertTrue(request.getValue().conditionExpression().contains("<> :policyViolation"));
    assertEquals("POLICY_VIOLATION", request.getValue().expressionAttributeValues().get(":policyViolation").s());
  }

  private CommerceCatalogCommand optionCommand(
      String source, String type, String color, String size) {
    return CommerceCatalogCommand.of(
        "options",
        source,
        type,
        "상품",
        "설명",
        "100",
        "GOODS",
        java.util.List.of(color),
        java.util.List.of(size),
        java.util.List.of(),
        false,
        "owner",
        "판매자",
        "cover.png",
        java.util.List.of("DAILY"),
        true,
        0L,
        "ON_SALE",
        "2026-10-01T00:00:00Z",
        "2026-10-01T00:00:00Z",
        "2026-10-01T00:00:00Z",
        "2026-10-10T00:00:00Z");
  }

  @Test
  void shoeSizeCodesSurviveCatalogStorageRoundTrip() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "shoe-options",
            "PRODUCT",
            "PRODUCT",
            "신발",
            "설명",
            "100",
            "SHOES",
            java.util.List.of("BLACK"),
            java.util.List.of("230", "235", "300"),
            java.util.List.of(),
            false,
            "owner",
            "판매자",
            "cover.png",
            java.util.List.of("CUTE"),
            true,
            0L,
            "ON_SALE",
            "2026-10-01T00:00:00Z",
            "2026-10-01T00:00:00Z",
            "2026-10-01T00:00:00Z",
            "2026-10-10T00:00:00Z");
    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);
    var catalog = CommerceCatalogDdbItemMapper.toDomain(item);
    assertEquals(
        java.util.List.of("230", "235", "300"),
        catalog.getSize().stream().map(size -> size.getCode()).toList());
    assertEquals(item.get("size"), CommerceCatalogDdbItemMapper.toItem(catalog).get("size"));
    assertEquals(
        item.get("size"), CommerceCatalogDdbItemMapper.toPatchValues(command).get(":size"));
  }

  @Test
  void productOptionsSurviveCatalogCreatePatchAndDomainMapping() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "product-options",
            "PRODUCT",
            "PRODUCT",
            "상품",
            "설명",
            "100",
            "GOODS",
            java.util.List.of("BLACK", "WHITE"),
            java.util.List.of("S", "M", "L"),
            java.util.List.of(),
            false,
            "owner",
            "판매자",
            "cover.png",
            java.util.List.of("DAILY"),
            true,
            0L,
            "ON_SALE",
            "2026-10-01T00:00:00Z",
            "2026-10-01T00:00:00Z",
            "2026-10-01T00:00:00Z",
            "2026-10-10T00:00:00Z");
    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);
    assertEquals(
        java.util.List.of("BLACK", "WHITE"),
        item.get("color").l().stream().map(AttributeValue::s).toList());
    assertEquals(
        java.util.List.of("S", "M", "L"),
        item.get("size").l().stream().map(AttributeValue::s).toList());
    assertEquals(2, CommerceCatalogDdbItemMapper.toDomain(item).getColor().size());
    assertEquals(3, CommerceCatalogDdbItemMapper.toDomain(item).getSize().size());
    Map<String, AttributeValue> roundTrip =
        CommerceCatalogDdbItemMapper.toItem(CommerceCatalogDdbItemMapper.toDomain(item));
    assertEquals(item.get("color"), roundTrip.get("color"));
    assertEquals(item.get("size"), roundTrip.get("size"));
    assertEquals(
        item.get("color"), CommerceCatalogDdbItemMapper.toPatchValues(command).get(":color"));
    assertEquals(
        item.get("size"), CommerceCatalogDdbItemMapper.toPatchValues(command).get(":size"));
    item.put("color", AttributeValue.fromS("BLACK"));
    item.put("size", AttributeValue.fromS("M"));
    assertEquals(1, CommerceCatalogDdbItemMapper.toDomain(item).getColor().size());
    assertEquals(1, CommerceCatalogDdbItemMapper.toDomain(item).getSize().size());
  }

  @Test
  void productDraftDoesNotWriteNullValueToEmojiOwnerGsiKey() {
    SerializeProductCatalogCommand payload =
        new CommerceCatalogConsumerEventServiceImplV1(
                null, Clock.systemUTC(), new ObjectMapper(), null)
            .deserialize(
                """
{"id":"719b91fd-ed09-4100-8bc4-dd3e43105c4b","name":"스케줄러 테스트1","description":"스케줄러 테스트1","price":"1000","category":"GOODS","color":"BLACK","size":"M","certificatesToString":["private/certs/users/ns-q_gYQswWoMRQow/products/719b91fd-ed09-4100-8bc4-dd3e43105c4b/2026/08/ea3cf025-4b80-4fca-be27-2521aa79c60b.pdf"],"certVisibility":false,"ownerSub":"d4983d9c-10e1-701e-7a44-49bfb2540651","ownerNickname":"아무개","thumbnailImageKey":"public/users/ns-q_gYQswWoMRQow/products/719b91fd-ed09-4100-8bc4-dd3e43105c4b/images/2026/08/db5e52c6-9cb6-4802-999c-e0d9735b456f.png","tags":["DAILY","GIFT","OUTER"],"searchable":true,"searchBoostScore":0,"status":"REVIEW_PENDING","createdAt":"2026-08-14T07:25:58.883098132Z","saleStartAt":"2026-08-15T00:00:00Z","saleEndAt":"2026-08-28T23:59:59Z"}
""");
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            payload.getId(),
            "PRODUCT",
            "PRODUCT",
            payload.getName(),
            payload.getDescription(),
            payload.getPrice(),
            payload.getCategory(),
            payload.getColor(),
            payload.getSize(),
            payload.getCertificatesToString(),
            payload.isCertVisibility(),
            payload.getOwnerSub(),
            payload.getOwnerNickname(),
            payload.getCoverImageKey(),
            payload.getTags(),
            payload.isSearchable(),
            payload.getSearchBoostScore(),
            payload.getStatus(),
            payload.getCreatedAt(),
            payload.getCreatedAt(),
            payload.getSaleStartAt(),
            payload.getSaleEndAt());

    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);

    assertEquals(
        "PRODUCT#719b91fd-ed09-4100-8bc4-dd3e43105c4b",
        item.get(CommerceCatalogDdbSchema.FIELD_ID).s());
    assertEquals("REVIEW_PENDING", item.get(CommerceCatalogDdbSchema.FIELD_STATUS).s());
    assertEquals("1000", item.get(CommerceCatalogDdbSchema.FIELD_PRICE).n());
    assertEquals("1786752000000", item.get(CommerceCatalogDdbSchema.FIELD_SALE_START_AT).n());
    assertEquals("1787961599000", item.get(CommerceCatalogDdbSchema.FIELD_SALE_END_AT).n());
    assertFalse(item.containsKey(CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY));
  }

  @Test
  void memeEmojiWithoutCategoryUsesDigitalCategoryForCategoryGsi() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "meme-emoji-1",
            "MEME_EMOJI",
            "EMOJI_ITEM",
            "밈모지",
            "설명",
            "100",
            null,
            null,
            null,
            java.util.List.of(),
            false,
            "owner-1",
            "판매자",
            "cover.png",
            java.util.List.of("DAILY"),
            false,
            0L,
            "COMING_SOON",
            "2026-09-09T00:00:00Z",
            "2026-09-09T00:00:01Z",
            "2026-09-10T00:00:00Z",
            "2026-09-20T00:00:00Z");

    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);

    assertEquals("DIGITAL", item.get(CommerceCatalogDdbSchema.FIELD_CATEGORY).s());
  }

  @Test
  void emojiWithoutCategoryUsesDigitalCategoryForCategoryGsi() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "emoji-1",
            "EMOJI",
            "EMOJI_ITEM",
            "이모지",
            "설명",
            "100",
            null,
            java.util.List.of("DIGITAL"),
            null,
            java.util.List.of(),
            false,
            "owner-1",
            "판매자",
            "cover.png",
            java.util.List.of("DAILY"),
            true,
            0L,
            "ON_SALE",
            "2026-09-09T00:00:00Z",
            "2026-09-09T14:30:04Z",
            "2026-09-09T00:00:00Z",
            "2026-09-26T23:59:59Z");

    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);

    assertEquals("DIGITAL", item.get(CommerceCatalogDdbSchema.FIELD_CATEGORY).s());
  }

  @Test
  void approvedEmojiStatusValuesUpdateCatalogAndSourceStatusToOnSale() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "emoji-1",
            "EMOJI",
            "EMOJI_ITEM",
            "이모지",
            "설명",
            "100",
            "DIGITAL",
            null,
            null,
            java.util.List.of(),
            false,
            "owner-1",
            "판매자",
            "cover.png",
            java.util.List.of("DAILY"),
            true,
            0L,
            "ON_SALE",
            "2026-09-09T00:00:00Z",
            "2026-09-09T10:56:37Z",
            "2026-09-09T00:00:00Z",
            "2026-09-09T23:59:59Z");

    Map<String, AttributeValue> values = CommerceCatalogDdbItemMapper.toStatusValues(command);

    assertEquals("ON_SALE", values.get(":status").s());
    assertEquals("EMOJI_ITEM#ON_SALE", values.get(":catalogStatus").s());
    assertEquals("EMOJI#ON_SALE", values.get(":sourceStatus").s());
  }

  @Test
  void memeEmojiFinalApprovalPatchesRegistrationPendingStatusAndSaleFields() {
    CommerceCatalogCommand command =
        CommerceCatalogCommand.of(
            "meme-emoji-1",
            "MEME_EMOJI",
            "EMOJI_ITEM",
            "밈모지",
            "설명",
            "100",
            "DIGITAL",
            null,
            null,
            java.util.List.of(),
            false,
            "owner-1",
            "판매자",
            "cover.png",
            java.util.List.of("DAILY"),
            false,
            0L,
            "REGISTRATION_PENDING",
            "2026-09-09T00:00:00Z",
            "2026-09-09T10:56:37Z",
            "2026-09-10T00:00:00Z",
            "2026-09-24T23:59:59Z");

    Map<String, AttributeValue> values = CommerceCatalogDdbItemMapper.toPatchValues(command);

    assertEquals("REGISTRATION_PENDING", values.get(":status").s());
    assertEquals("EMOJI_ITEM#REGISTRATION_PENDING", values.get(":catalogStatus").s());
    assertEquals("MEME_EMOJI#REGISTRATION_PENDING", values.get(":sourceStatus").s());
    assertEquals("100", values.get(":price").n());
    assertEquals("1788998400000", values.get(":saleStartAt").n());
    assertEquals("1790294399000", values.get(":saleEndAt").n());
    assertEquals(
        CommerceCatalogStatus.REGISTRATION_PENDING,
        CommerceCatalogDdbItemMapper.toDomain(CommerceCatalogDdbItemMapper.toCreateItem(command))
            .getStatus());
    String expression = CommerceCatalogDdbExpressions.updatePatchCatalogFields();
    assertEquals(expression.indexOf("#ownerNickname"), expression.lastIndexOf("#ownerNickname"));
    assertEquals(expression.indexOf("#imageKeyList"), expression.lastIndexOf("#imageKeyList"));
  }
}
