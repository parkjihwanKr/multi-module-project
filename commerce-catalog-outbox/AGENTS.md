# Commerce Catalog Outbox AGENTS.md

## Module Responsibility

`:commerce-catalog-outbox`는 Product / Emoji / MemeEmoji 같은 원본 도메인에서 발생한 상품성 변경을 Commerce Catalog projection으로 전달하기 위한 DynamoDB outbox 계약과 저장 어댑터를 담당한다.

이 모듈의 목적은 통합 상품 조회 페이지에 필요한 스냅샷 갱신 요청을 남기는 것이다. 결제, 환불, 재고 보상처럼 외부 시스템 재시도와 DLQ가 중요한 Saga 흐름을 담당하지 않는다.

## Stream Processing Policy

현재 기본 처리 방식은 다음을 유지한다.

```text
원본 도메인 PutItemRequest / UpdateItemRequest
-> CommerceCatalogOutbox row 저장
-> DynamoDB Stream
-> CommerceCatalogOutboxStreamHandler
-> CommerceCatalog projection 갱신
```

SQS는 기본적으로 추가하지 않는다.

이유는 다음과 같다.

```text
1. 이 outbox는 비동기 보상 Saga가 아니라 projection 동기화 목적이다.
2. DynamoDB Stream batch item failure로 실패 record 단위 재시도가 가능하다.
3. SQS를 추가하면 queue, DLQ, messageGroupId, deduplicationId, consumer, IAM, CloudFormation 관리 비용이 늘어난다.
4. 현재 목적에서는 운영 복잡도 증가가 안정성 이득보다 크다.
```

## Ordering Rule

SQS `messageGroupId`는 SQS FIFO 전용 개념이므로, 현재 DynamoDB Stream 직접 처리 구조에는 추가하지 않는다.

대신 같은 `sourceType + sourceId`의 오래된 이벤트가 늦게 도착해 최신 Commerce Catalog projection을 덮어쓰지 않도록 projection 저장 계층에서 stale event를 방어한다.

권장 기준은 다음과 같다.

```text
1. outbox의 createdAt을 projection event occurredAt으로 사용한다.
2. CommerceCatalog.updatedAt은 projection에 반영된 outbox occurredAt으로 저장한다.
3. update / approve / reject / delete / restore 반영 시 기존 updatedAt보다 오래된 이벤트는 무시한다.
4. row가 아직 없어서 update 계열 이벤트를 반영할 수 없는 경우에는 실패로 남겨 Stream 재시도를 탄다.
```

## When To Add SQS

아래 조건이 생기기 전까지는 SQS를 추가하지 않는다.

```text
1. projection 처리 시간이 길어져 Stream Lambda 재시도만으로 처리량 제어가 어렵다.
2. DLQ 기반 운영 재처리가 반드시 필요하다.
3. 원본 도메인 변경과 projection 처리 사이에 별도 consumer 확장성이 필요하다.
4. sourceId 단위 순서 보장을 FIFO queue로 강제해야 할 만큼 이벤트 경쟁이 잦다.
```

그 경우에도 먼저 `sourceType + sourceId` 단위 멱등성, `occurredAt` 기반 stale 방어, projection command의 idempotency를 점검한다.
