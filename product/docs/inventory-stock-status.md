# 옵션 재고와 상품 판매 상태

`Product.inventoryIds`에 등록한 옵션별 Inventory를 합산한다. 기존 상품은 productId 단일 키를 조회한다.

| 판매 가능 수량 합계 | 예약 수량 합계 | Product / CommerceCatalog 상태 |
| --- | --- | --- |
| 0 초과 | 무관 | ON_SALE |
| 0 | 0 초과 | TEMPORARILY_SOLD_OUT |
| 0 | 0 | SOLD_OUT |

판매 종료 시각이 지났으면 재고가 반환되어도 SALE_ENDED로 처리한다. 검수·반려·삭제·판매 예정 상품은 재고 이벤트로 판매 상태로 바꾸지 않는다.

## 이벤트 경로

1. 주문 생성·결제·만료·취소·환불에서 옵션 Inventory 수량을 변경한다.
2. Inventory의 NEW_AND_OLD_IMAGES Stream에서 수량 변경을 감지한다.
3. Stream eventId를 키로 INVENTORY_STOCK_CHANGED InventoryOutbox를 멱등 저장한다.
4. 기존 Outbox Stream → SQS → consumer에서 최신 재고를 다시 조회한다.
5. Product 상태와 STOCK_STATUS_CHANGED CommerceCatalogOutbox를 같은 트랜잭션으로 저장한다.
6. CommerceCatalog consumer가 상태와 목록 인덱스를 변경한다. Product 버전으로 중복·역순 상태 이벤트를 차단한다.

PrepareOrderLine의 15분 점유가 만료되면 기존 ORDER_EXPIRE 소비자가 Inventory와 InventoryReservation을 같은 트랜잭션으로 반환한다. 이후 위 이벤트 경로에서 ON_SALE을 복구한다. 재고 반환을 상태 consumer에서 다시 실행하지 않는다.

임시 품절 상품은 공개 조회를 허용하고 ON_SALE 목록 인덱스에 남긴다. 응답의 실제 status는 TEMPORARILY_SOLD_OUT이다. 주문 정책은 ON_SALE만 허용하며 최종 Inventory 조건부 쓰기가 수량을 검증한다. 프론트 상품 목록과 상세는 임시 품절을 표시하고 구매 버튼을 비활성화한다.

## 원자성 및 배포

Product 버전 조건으로 동시에 처리한 상태 이벤트를 재시도한다. DynamoDB 트랜잭션의 100개 항목 제한 안에서는 읽은 옵션 수량도 조건 검증한다. 더 큰 옵션 목록은 등록 제한 없이 전체 수량을 조회하며 후속 Stream 이벤트로 상태가 수렴한다. 상태 응답은 비동기 반영되므로 주문의 재고 조건 검증을 생략할 수 없다.

`infra/cfn/inventory/inventory.yml`에 Inventory Stream, event source mapping, Product 및 Catalog Outbox 테이블 환경 변수와 IAM 권한을 추가했다. 변경한 Lambda 아티팩트와 CloudFormation을 함께 배포해야 동작한다. 기존 데이터의 상태를 일괄 변경하는 백필은 수행하지 않는다.
