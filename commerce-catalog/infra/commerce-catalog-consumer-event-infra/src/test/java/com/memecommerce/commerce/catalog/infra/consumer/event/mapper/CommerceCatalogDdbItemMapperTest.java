package com.memecommerce.commerce.catalog.infra.consumer.event.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.infra.consumer.event.service.CommerceCatalogConsumerEventServiceImplV1;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.SerializeProductCatalogCommand;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

class CommerceCatalogDdbItemMapperTest {

  @Test
  void productDraftDoesNotWriteNullValueToEmojiOwnerGsiKey() {
    SerializeProductCatalogCommand payload = new CommerceCatalogConsumerEventServiceImplV1(
        null, Clock.systemUTC(), new ObjectMapper(), null, null)
        .deserialize("""
            {"id":"719b91fd-ed09-4100-8bc4-dd3e43105c4b","name":"스케줄러 테스트1","description":"스케줄러 테스트1","price":"1000","category":"GOODS","color":"BLACK","size":"M","certificatesToString":["private/certs/users/ns-q_gYQswWoMRQow/products/719b91fd-ed09-4100-8bc4-dd3e43105c4b/2026/08/ea3cf025-4b80-4fca-be27-2521aa79c60b.pdf"],"certVisibility":false,"ownerSub":"d4983d9c-10e1-701e-7a44-49bfb2540651","ownerNickname":"아무개","thumbnailImageKey":"public/users/ns-q_gYQswWoMRQow/products/719b91fd-ed09-4100-8bc4-dd3e43105c4b/images/2026/08/db5e52c6-9cb6-4802-999c-e0d9735b456f.png","tags":["DAILY","GIFT","OUTER"],"searchable":true,"searchBoostScore":0,"status":"REVIEW_PENDING","createdAt":"2026-08-14T07:25:58.883098132Z","saleStartAt":"2026-08-15T00:00:00Z","saleEndAt":"2026-08-28T23:59:59Z"}
            """);
    CommerceCatalogCommand command = CommerceCatalogCommand.of(
        payload.getId(), "PRODUCT", "PRODUCT", payload.getName(), payload.getDescription(),
        payload.getPrice(), payload.getCategory(), payload.getColor(), payload.getSize(),
        payload.getCertificatesToString(), payload.isCertVisibility(), payload.getOwnerSub(),
        payload.getOwnerNickname(), payload.getCoverImageKey(), payload.getTags(),
        payload.isSearchable(), payload.getSearchBoostScore(), payload.getStatus(),
        payload.getCreatedAt(), payload.getCreatedAt(), payload.getSaleStartAt(), payload.getSaleEndAt());

    Map<String, AttributeValue> item = CommerceCatalogDdbItemMapper.toCreateItem(command);

    assertEquals("PRODUCT#719b91fd-ed09-4100-8bc4-dd3e43105c4b",
        item.get(CommerceCatalogDdbSchema.FIELD_ID).s());
    assertEquals("REVIEW_PENDING", item.get(CommerceCatalogDdbSchema.FIELD_STATUS).s());
    assertEquals("1000", item.get(CommerceCatalogDdbSchema.FIELD_PRICE).n());
    assertEquals("1786838400000", item.get(CommerceCatalogDdbSchema.FIELD_SALE_START_AT).n());
    assertEquals("1788047999000", item.get(CommerceCatalogDdbSchema.FIELD_SALE_END_AT).n());
    assertFalse(item.containsKey(CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY));
  }
}
