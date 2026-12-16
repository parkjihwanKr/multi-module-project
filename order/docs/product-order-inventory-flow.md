# 상품 주문과 재고 처리 흐름

`POST /v2/orders/prepare`에서 일반 실물 상품을 주문할 때 옵션별 재고를 예약하고, 결제 결과에 따라 차감하거나 반환한다. 아래의 주문 상태는 재고를 처리하는 시점의 상태를 나타낸다.

![상품 주문과 재고 예약·해제 흐름도](../../docs/assets/product-order-inventory-flow.png)

## 주문 준비와 재고 예약

1. 단일 `PRODUCT` 요청은 SQS FIFO에 접수되고 `202 Accepted`를 반환한다. 이 응답은 접수 완료를 뜻하며, 실제 재고 예약은 큐 소비자가 주문을 생성할 때 실행한다. 여러 항목을 담은 주문은 동기 준비 경로를 사용한다.
2. 주문 준비에서 상품과 옵션의 판매 조건을 확인한다. DynamoDB 트랜잭션은 각 옵션의 판매 가능 수량이 주문 수량 이상일 때만 재고를 예약한다. 동시 요청으로 재고가 부족해지면 조건 검사에 실패한 주문의 트랜잭션 전체가 반영되지 않는다.
3. 같은 트랜잭션에서 주문을 `PAYMENT_PENDING`으로 저장하고, 옵션별 수량을 갱신하며, `HELD` 상태의 재고 예약과 `ORDER_EXPIRE` Outbox 이벤트를 기록한다. 결제 만료 시각은 주문 생성 시각으로부터 15분 뒤다.

## 결제 결과에 따른 옵션 재고 변경

`q`는 해당 옵션의 주문 수량이다.

| 처리 | 주문 상태 | 재고 예약 상태 | 판매 가능 `availableQty` | 예약 `reservedQty` | 총재고 `totalQty` |
| --- | --- | --- | ---: | ---: | ---: |
| 주문 준비 완료 | `PAYMENT_PENDING` | `HELD` | −q | +q | 0 |
| 결제 확정 | `PAID` | `HELD` → `CONSUMED` | 0 | −q | −q |
| 미결제 만료, 결제 전 취소 또는 결제 확정 실패 | `CANCELLED` | `HELD` → `RELEASED` | +q | −q | 0 |
| 결제 후 환불 완료 | `REFUNDED` | `CONSUMED` → `REFUNDED` | +q | 0 | +q |

표의 `0`은 수량 변화가 없다는 뜻이다. 결제 확정 때는 예약 수량과 총재고를 차감한다. 판매 가능 수량은 주문 준비에서 이미 차감했다. 재고 차감과 반환은 이전 주문·예약 상태를 확인하는 조건부 쓰기로 처리한다.

## 만료와 결제 확정이 겹칠 때

`ORDER_EXPIRE` Outbox를 읽은 주문 Stream 소비자가 만료 시각에 맞춰 SQS 지연 메시지를 발행한다. 만료 소비자는 처리 시점의 주문 상태를 확인한다.

- `PAYMENT_PENDING`이면 주문을 만료 처리하고 예약 수량을 판매 가능 수량으로 반환한다.
- `PAYMENT_CONFIRMING`이면 PG 승인 결과를 조회한다. `DONE`이면 주문 ID, 결제 키, 금액, 통화를 확인해 결제를 확정한다. `ABORTED`이면 결제 실패로 처리하고 예약을 해제한다.
- PG 결과가 미확정이거나 주문 정보가 일치하지 않으면 재고 예약을 유지한 상태에서 메시지 처리를 실패시킨다. 미완료 결과는 재시도에서 다시 확인할 수 있다.

## 재고 변경 후 상품 카탈로그 반영

재고 저장 이후 Inventory Stream에서 수량 변경을 감지한다. Inventory Outbox와 SQS를 거쳐 소비자가 최신 옵션 재고를 다시 읽고, Product 판매 상태와 CommerceCatalog Outbox를 같은 트랜잭션으로 저장한다. CommerceCatalog 소비자가 공개 상태와 목록 인덱스를 갱신한다.

| 전체 옵션의 판매 가능 수량 | 전체 옵션의 예약 수량 | 판매 상태 |
| ---: | ---: | --- |
| 0 초과 | 무관 | `ON_SALE` |
| 0 | 0 초과 | `TEMPORARILY_SOLD_OUT` |
| 0 | 0 | `SOLD_OUT` |

위 표는 재고에 따라 판매 상태를 변경할 수 있는 상품에 적용된다. 판매 종료 시각이 지나면 재고가 반환돼도 `SALE_ENDED`로 처리한다. 카탈로그 상태는 비동기로 반영되므로, 주문 준비의 DynamoDB 트랜잭션에서 실제 옵션 재고를 다시 검증한다.

## 관련 코드와 문서

- [주문 준비 API 라우팅](../adapters/lambda-prepare/src/main/java/com/memecommerce/order/adapters/lambda/prepare/PrepareOrderLineHandler.java)
- [주문·재고 예약 트랜잭션](../infra/order-ddb-infra/src/main/java/com/memecommerce/order/infra/ddb/mapper/OrderLineDdbRequestMapper.java)
- [옵션 재고 조건부 갱신](../../inventory/infra/inventory-export-infra/src/main/java/com/memecommerce/inventory/infra/export/repository/InventoryOrderTxnDdbAdapterV1.java)
- [주문 만료 이벤트 발행](../infra/order-stream-event-infra/src/main/java/com/memecommerce/order/infra/stream/event/service/OrderStreamEventServiceImplV1.java)
- [주문 만료 및 PG 승인 결과 확인](../app/order-consumer-event-app/src/main/java/com/memecommerce/order/app/consumer/event/OrderConsumerEventServiceImplV1.java)
- [옵션 재고와 상품 판매 상태](../../product/docs/inventory-stock-status.md)
