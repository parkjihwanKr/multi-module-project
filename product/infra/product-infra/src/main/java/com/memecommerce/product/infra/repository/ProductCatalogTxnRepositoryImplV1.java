package com.memecommerce.product.infra.repository;

import com.memecommerce.product.port.txn.ProductCatalogTxnRepositoryV1;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

@Deprecated
@RequiredArgsConstructor
public class ProductCatalogTxnRepositoryImplV1 implements ProductCatalogTxnRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final Clock clock;

  private final String productTable;
  private final String inventoryTable;

  @Override
  public CreateTxnResult create(CreateTxnCommand cmd) {
    Instant now = clock.instant();
    String productId = UUID.randomUUID().toString();

    String status = "ACTIVE";
    String statusCreatedAt = status + "#" + now.toEpochMilli();

    // 1) Product item
    Map<String, AttributeValue> productItem = new HashMap<>();
    productItem.put("id", AttributeValue.fromS(productId));
    productItem.put("userSub", AttributeValue.fromS(cmd.getUserSub()));
    productItem.put("ownerNickname", AttributeValue.fromS(cmd.getOwnerNickname()));
    productItem.put("name", AttributeValue.fromS(cmd.getName()));

    if (blankToNull(cmd.getDescription()) != null) {
      productItem.put("description", AttributeValue.fromS(blankToNull(cmd.getDescription())));
    }

    productItem.put("price", AttributeValue.fromN(cmd.getPrice().toPlainString()));
    productItem.put("status", AttributeValue.fromS(status));
    productItem.put("statusCreatedAt", AttributeValue.fromS(statusCreatedAt));
    productItem.put("certVisibility", AttributeValue.fromBool(cmd.isCertVisibility()));
    productItem.put("createdAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    productItem.put("updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    if (blankToNull(cmd.getCoverImageKey()) != null) {
      productItem.put("coverImageKey", AttributeValue.fromS(blankToNull(cmd.getCoverImageKey())));
    }

    if (!nullToEmpty(cmd.getImageKeyList()).isEmpty()) {
      productItem.put("imageKeyList", toStringList(nullToEmpty(cmd.getImageKeyList())));
    }

    if (!nullToEmpty(cmd.getCertificateKeyList()).isEmpty()) {
      productItem.put(
          "certificateKeyList",
          toStringList(nullToEmpty(cmd.getCertificateKeyList())));
    }

    Put putProduct = Put.builder()
        .tableName(productTable)
        .item(productItem)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .build();

    // 2) Inventory item
    // totalQty, availQty = 요청 온 수, reservedQty = 새로 생성되었기에, 무조건 0
    Long totalQty = cmd.getQuantity();
    Long availQty = totalQty;
    Long reservedQty = totalQty - availQty;
    Map<String, AttributeValue> inventoryItem = new HashMap<>();
    inventoryItem.put("productId", AttributeValue.fromS(productId));
    inventoryItem.put("availableQty", AttributeValue.fromN(Long.toString(availQty)));
    inventoryItem.put("reservedQty", AttributeValue.fromN(Long.toString(reservedQty)));
    inventoryItem.put("totalQty", AttributeValue.fromN(Long.toString(totalQty)));
    inventoryItem.put("createdAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    inventoryItem.put("updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    Put putInventory = Put.builder()
        .tableName(inventoryTable)
        .item(inventoryItem)
        .conditionExpression("attribute_not_exists(#pid)")
        .expressionAttributeNames(Map.of("#pid", "productId"))
        .build();

    // 3) Name Unique item (DB-level uniqueness)
    //    - same table(productTable)에 "유니크 잠금" 아이템 저장
    String normalizedName = normalizeName(cmd.getName());
    String uniqueId = "UNIQUE#PRODUCT_NAME#" + normalizedName;

    Map<String, AttributeValue> uniqueItem = new HashMap<>();
    uniqueItem.put("id", AttributeValue.fromS(uniqueId)); // productTable PK와 동일 키 속성명 사용
    uniqueItem.put("productId", AttributeValue.fromS(productId));
    uniqueItem.put("name", AttributeValue.fromS(cmd.getName())); // 원문 저장(선택)
    uniqueItem.put("createdAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    Put putUniqueName = Put.builder()
        .tableName(productTable)
        .item(uniqueItem)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .build();

    // 4) TransactWrite (Product + Inventory + UniqueName)
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder().put(putProduct).build(),
                TransactWriteItem.builder().put(putInventory).build(),
                TransactWriteItem.builder().put(putUniqueName).build()
            )
            .build()
    );

    // 응답(기존 로직 유지)
    return cmd.isCertVisibility()
        ? CreateTxnResult.of(
        productId, cmd.getName(), cmd.getDescription(),
        cmd.getOwnerNickname(), cmd.getCoverImageKey(),
        cmd.getImageKeyList(), now, availQty, reservedQty, totalQty)
        : CreateTxnResult.of(
            productId, cmd.getName(), cmd.getDescription(), cmd.getPrice(),
            cmd.getOwnerNickname(), cmd.getCoverImageKey(),
            cmd.getImageKeyList(), cmd.getCertificateKeyList(), now,
            availQty, reservedQty, totalQty);
  }

  @Override
  public UpdateTxnResult update(UpdateTxnCommand cmd) {
    Instant now = clock.instant();

    // 0) 입력 최소 검증
    if (cmd == null)
      throw new IllegalArgumentException("cmd is null");
    if (blankToNull(cmd.getId()) == null)
      throw new IllegalArgumentException("id is blank");
    if (blankToNull(cmd.getUserSub()) == null)
      throw new IllegalArgumentException("userSub is blank");

    // 1) Product UpdateExpression 구성
    Map<String, String> ean = new HashMap<>();
    Map<String, AttributeValue> eav = new HashMap<>();
    List<String> sets = new ArrayList<>();
    List<String> removes = new ArrayList<>();

    // key names
    ean.put("#id", "id");
    ean.put("#userSub", "userSub");
    ean.put("#updatedAt", "updatedAt");

    // updatedAt은 항상 갱신
    sets.add("#updatedAt = :updatedAt");
    eav.put(":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    // name (필수 정책이면 null 금지로 막아야 함)
    if (blankToNull(cmd.getName()) != null) {
      ean.put("#name", "name");
      sets.add("#name = :name");
      eav.put(":name", AttributeValue.fromS(cmd.getName()));

      ean.put("#statusCreatedAt", "statusCreatedAt");
      sets.add("#statusCreatedAt = :sca");
      eav.put(":sca", AttributeValue.fromS(cmd.getStatus() + "#" + now.toEpochMilli()));
    }

    // description
    ean.put("#description", "description");
    if (blankToNull(cmd.getDescription()) != null) {
      sets.add("#description = :description");
      eav.put(":description", AttributeValue.fromS(cmd.getDescription()));
    } else {
      removes.add("#description");
    }

    // price
    ean.put("#price", "price");
    if (cmd.getPrice() != null) {
      sets.add("#price = :price");
      eav.put(":price", AttributeValue.fromN(cmd.getPrice().toPlainString()));
    } else {
      removes.add("#price");
    }

    // coverImageKey
    ean.put("#coverImageKey", "coverImageKey");
    if (blankToNull(cmd.getCoverImageKey()) != null) {
      sets.add("#coverImageKey = :coverImageKey");
      eav.put(":coverImageKey", AttributeValue.fromS(cmd.getCoverImageKey()));
    } else {
      removes.add("#coverImageKey");
    }

    // imageKeyList
    ean.put("#imageKeyList", "imageKeyList");
    if (cmd.getImageKeyList() != null) {
      if (!cmd.getImageKeyList().isEmpty()) {
        sets.add("#imageKeyList = :imageKeyList");
        eav.put(":imageKeyList", toStringList(cmd.getImageKeyList()));
      } else {
        // 빈 리스트면 필드 제거(원하면 빈 리스트 저장으로 바꿀 수 있음)
        removes.add("#imageKeyList");
      }
    }
    // certificateKeyList
    ean.put("#certificateKeyList", "certificateKeyList");
    if (cmd.getCertificateKeyList() != null) {
      if (!cmd.getCertificateKeyList().isEmpty()) {
        sets.add("#certificateKeyList = :certificateKeyList");
        eav.put(":certificateKeyList", toStringList(cmd.getCertificateKeyList()));
      } else {
        removes.add("#certificateKeyList");
      }
    }

    // certVisibility
    ean.put("#certVisibility", "certVisibility");
    sets.add("#certVisibility = :certVisibility");
    eav.put(":certVisibility", AttributeValue.fromBool(cmd.isCertVisibility()));

    StringBuilder updateExpr = new StringBuilder();
    if (!sets.isEmpty()) {
      updateExpr.append("SET ").append(String.join(", ", sets)).append(" ");
    }
    if (!removes.isEmpty()) {
      updateExpr.append("REMOVE ").append(String.join(", ", removes));
    }

    // 2) 소유자 조건부 업데이트
    // - item 존재 + owner(userSub) 일치 조건
    String condition = "attribute_exists(#id) AND #userSub = :userSub";
    eav.put(":userSub", AttributeValue.fromS(cmd.getUserSub()));

    var updateProduct = Update.builder()
        .tableName(productTable)
        .key(Map.of("id", AttributeValue.fromS(cmd.getId())))
        .updateExpression(updateExpr.toString().trim())
        .conditionExpression(condition)
        .expressionAttributeNames(ean)
        .expressionAttributeValues(eav)
        .build();

    List<TransactWriteItem> txItems = new ArrayList<>();
    txItems.add(TransactWriteItem.builder().update(updateProduct).build());

    // 3) 상품명 유니크 락 변경(옵션)
    // - 변경 여부 판단을 위해 이전 정규화명이 필요
    // - cmd.getPrevName()/getPreviousNormalizedName() 중 하나를 사용하도록 맞춰줘야 함
    String newNorm = normalizeName(cmd.getName());
    String prevNorm = cmd.getPreviousNormalizedName();

    boolean nameChanged = (prevNorm != null && !prevNorm.equals(newNorm));
    if (nameChanged) {
      // 3-1) 새 UNIQUE 아이템 Put (없어야 함)
      String newUniqueId = "UNIQUE#PRODUCT_NAME#" + newNorm;

      Map<String, AttributeValue> uniqueItem = new HashMap<>();
      uniqueItem.put("id", AttributeValue.fromS(newUniqueId));
      uniqueItem.put("productId", AttributeValue.fromS(cmd.getId()));
      uniqueItem.put("name", AttributeValue.fromS(cmd.getName()));
      uniqueItem.put("createdAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

      Put putNewUnique = Put.builder()
          .tableName(productTable)
          .item(uniqueItem)
          .conditionExpression("attribute_not_exists(#id)")
          .expressionAttributeNames(Map.of("#id", "id"))
          .build();

      txItems.add(TransactWriteItem.builder().put(putNewUnique).build());

      // 3-2) 기존 UNIQUE 아이템 Delete (내 상품에 매핑된 것만 지우도록 조건)
      String oldUniqueId = "UNIQUE#PRODUCT_NAME#" + prevNorm;

      var deleteOldUnique = Delete.builder()
          .tableName(productTable)
          .key(Map.of("id", AttributeValue.fromS(oldUniqueId)))
          .conditionExpression("attribute_exists(#id) AND #productId = :pid")
          .expressionAttributeNames(Map.of("#id", "id", "#productId", "productId"))
          .expressionAttributeValues(Map.of(":pid", AttributeValue.fromS(cmd.getId())))
          .build();

      txItems.add(TransactWriteItem.builder().delete(deleteOldUnique).build());
    }

    // 4) 트랜잭션 실행
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(txItems)
            .build()
    );

    // 5) 결과 반환
    return UpdateTxnResult.of(
        cmd.getId(), cmd.getName(), cmd.getDescription(), cmd.getQuantity(),
        cmd.getOwnerNickname(), cmd.getCoverImageKey(), cmd.getImageKeyList(), now);
  }

  /**
   * 상품명 유니크 판단을 위한 정규화.
   * 정책은 "항상 동일하게" 적용되어야 함(생성/수정/삭제/조회).
   */
  private static String normalizeName(String name) {
    if (name == null) return "";
    // trim + 연속 공백 1칸 + 소문자(영문)
    return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  private static String blankToNull(String v) {
    return (v == null || v.isBlank()) ? null : v;
  }

  private static <T> List<T> nullToEmpty(List<T> v) {
    return v == null ? Collections.emptyList() : v;
  }

  private static AttributeValue toStringList(List<String> list) {
    List<AttributeValue> av = new ArrayList<>(list.size());
    for (String s : list) {
      if (s != null && !s.isBlank()) av.add(AttributeValue.fromS(s));
    }
    return AttributeValue.fromL(av);
  }
}
