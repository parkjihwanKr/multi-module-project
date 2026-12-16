package com.memecommerce.settlement.infra.mapper;

import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromN;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS;

import com.memecommerce.settlement.domain.entity.Settlement;
import com.memecommerce.settlement.domain.entity.SettlementMonthlySummary;
import com.memecommerce.settlement.domain.entity.SettlementPayoutStatus;
import com.memecommerce.settlement.domain.entity.SettlementSnapshot;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class SettlementDdbItemMapper {
  private SettlementDdbItemMapper() {}

  public static Map<String, AttributeValue> snapshot(SettlementSnapshot snapshot) {
    var item = new HashMap<>(key("ORDER#" + snapshot.orderId(), "LINE#" + snapshot.lineId()));
    item.put("orderId", fromS(snapshot.orderId()));
    item.put("sellerId", fromS(snapshot.sellerId()));
    item.put("productId", fromS(snapshot.productId()));
    item.put("policyVersion", fromS(snapshot.policyVersion()));
    item.put("ratePercent", number(snapshot.ratePercent()));
    item.put("saleAmount", number(snapshot.amounts().saleAmount()));
    item.put("commission", number(snapshot.amounts().commission()));
    item.put("sellerProceeds", number(snapshot.amounts().sellerProceeds()));
    item.put("orderedAt", fromS(snapshot.orderedAt().toString()));
    return item;
  }

  public static Settlement entry(Map<String, AttributeValue> item) {
    Long rate = decimal(item, "ratePercent");
    String status = text(item, "payoutStatus");
    return new Settlement(text(item, "sk"), text(item, "orderId"), text(item, "productId"),
        text(item, "policyVersion"), rate == null ? null : Math.toIntExact(rate),
        decimal(item, "saleAmount"), decimal(item, "commission"), decimal(item, "sellerProceeds"),
        text(item, "confirmedAt"), status == null ? null : SettlementPayoutStatus.valueOf(status), text(item, "paidAt"));
  }

  public static SettlementMonthlySummary summary(Map<String, AttributeValue> item) {
    return new SettlementMonthlySummary(text(item, "sk"), decimal(item, "saleAmount"), decimal(item, "commission"),
        decimal(item, "sellerProceeds"), decimal(item, "pendingAmount"), decimal(item, "paidAmount"));
  }

  public static String monthKey(String sellerId, YearMonth month) {
    return "SELLER#" + sellerId + "#" + month;
  }

  public static Map<String, AttributeValue> key(String pk, String sk) {
    return Map.of("pk", fromS(pk), "sk", fromS(sk));
  }

  public static AttributeValue number(long value) {
    return fromN(Long.toString(value));
  }

  private static Long decimal(Map<String, AttributeValue> item, String field) {
    var value = item.get(field);
    return value == null || value.n() == null ? null : Long.parseLong(value.n());
  }

  private static String text(Map<String, AttributeValue> item, String field) {
    var value = item.get(field);
    return value == null ? null : value.s();
  }
}
