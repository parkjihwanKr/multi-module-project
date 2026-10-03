package com.memecommerce.promotion.infra.ddb.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

class PromotionItemMapperTest {

  @Test
  void storesAndRestoresTargetName() {
    Promotion promotion = Promotion.builder()
        .id("promotion-1")
        .targetType(PromotionTargetType.EMOJI)
        .targetId("emoji-1")
        .targetName("웃는 고양이 이모지")
        .build();

    Map<String, AttributeValue> item = PromotionItemMapper.toItem(promotion);
    Promotion restored = PromotionItemMapper.toDomain(item);

    assertEquals("웃는 고양이 이모지", item.get(PromotionDdbSchema.FIELD_TARGET_NAME).s());
    assertEquals("웃는 고양이 이모지", restored.getTargetName());
  }
}
