# 색상·사이즈 조합별 재고

상품 초안의 옵션별 재고 생성과 OrderLine 기반 주문·예약·결제·만료·취소·환불에 조합별 식별자를 적용했다. 재고에 따른 상품 판매 상태는 [재고 상태 처리](inventory-stock-status.md)를 따른다.

## 식별자와 모델

Inventory의 `productId` PK 속성에 `productId#colorCode#sizeCode` 값을 저장한다. 예를 들어 `prd-001#BLACK#M`, `prd-001#BLACK#L`은 서로 다른 재고 아이템이다. 실제 상품 ID는 `baseProductId`로 남긴다. Product outbound port가 도메인 enum을 검증하고 공통 `ProductInventoryKey`에서 키를 생성한다. 클라이언트가 임의로 보낸 inventoryId를 신뢰하지 않는다.

현재 `Product`에는 quantity 필드가 없고, `Inventory`가 totalQty, availableQty, reservedQty를 관리한다. 이 분리를 유지한다.

| 영역 | 현재 변경 |
| --- | --- |
| Product | color/size 리스트와 실제 등록 조합의 `inventoryIds` 목록을 저장한다. |
| 생성 요청 | variants 항목마다 color, size, quantity를 받는다. |
| Inventory | 각 복합키에 독립적인 totalQty, availableQty, reservedQty, ver를 저장한다. baseProductId를 별도 속성으로 남긴다. |
| CommerceCatalog | color/size 리스트와 Product 상태를 projection한다. |
| 주문/예약 | 주문 항목에 productId, inventoryId, color, size를 저장한다. 예약과 보상도 inventoryId를 사용한다. |

입력 예시:

```json
{
  "variants": [
    { "color": "BLACK", "size": "M", "quantity": 3 },
    { "color": "BLACK", "size": "L", "quantity": 4 }
  ]
}
```

색상 리스트와 사이즈 리스트의 모든 조합을 자동으로 만들지 않는다. 판매자가 등록한 조합만 판매할 수 있다. 동일 색상·사이즈의 중복 등록은 거부한다. 전체 수량 7은 조합 수량 합계이며, 별도 입력값으로 중복 관리하지 않는다.

## 조회와 원자성

- Inventory는 단일 productId PK를 사용하므로 문자열 prefix만으로 같은 상품의 옵션을 Query할 수 없다. Product.inventoryIds에 저장한 키로 조회한다.
- 주문 시 해당 조합 아이템을 조건부 업데이트하고 ver 및 availableQty를 검증한다.
- 상품 품절은 Inventory Stream → InventoryOutbox 소비 시 최신 옵션 재고를 합산하여 판단한다.
- 카탈로그 재고 projection은 최신 재고를 보장하지 않는다. 결제/주문 가능 여부는 항상 Inventory 조건부 쓰기로 확정한다.

## 반드시 함께 바꿀 흐름

FileOutbox PRODUCT_DRAFT_CREATE의 variants payload → 상품/옵션 재고 생성 → 카탈로그 outbox → 장바구니/주문 항목 → 예약 → 결제 후 차감 → 취소/환불/예약 해제.

같은 productId의 BLACK/M과 BLACK/L이 하나의 주문 항목으로 합쳐지지 않도록 장바구니와 주문의 병합 기준도 inventoryId까지 포함한다. 멱등성 키와 outbox payload에도 해당 옵션 식별자를 보존한다.

## 기존 데이터 전환

단일 옵션 상품은 기존 productId 재고를 검증된 한 조합으로 전환할 수 있다. 여러 색상·사이즈가 이미 등록된 상품의 재고를 어떤 조합에 배분할지는 저장된 총수량만으로 알 수 없다. 판매자가 배분해야 하며 임의 분할하지 않는다.

기존 주문과 HELD 예약이 가리키는 productId 재고는 전환 중 계속 조회·해제 가능해야 한다. 옵션별 키를 활성화하는 상품과 기존 상품을 구분하고, 미결 예약이 있는 재고를 단순히 키만 바꿔 삭제하지 않는다.
