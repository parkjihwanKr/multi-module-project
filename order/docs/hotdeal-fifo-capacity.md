# 단일 상품 핫딜 주문 접수와 용량 검증

## 주문 접수

`POST /v2/orders/prepare`에서 항목이 `PRODUCT` 한 종류이면 주문 준비를 FIFO에 접수하고 `202 Accepted`를 반환한다. 여러 항목 또는 디지털 상품 주문은 기존 동기 경로를 사용한다. 기존 `Idempotency-Key` UUID를 `requestId` 및 SQS `MessageDeduplicationId`로 사용하고, `productId`를 `MessageGroupId`로 사용한다.

```json
{
  "statusCode": 202,
  "ok": true,
  "data": {
    "requestId": "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0",
    "status": "QUEUED",
    "orderId": null,
    "errorCode": null
  },
  "message": "success"
}
```

`202`는 큐 접수 성공이며 주문 성공을 뜻하지 않는다. 클라이언트는 `GET /v2/orders/prepare/queue/{requestId}`로 상태를 조회한다. `SUCCEEDED`와 `orderId`를 확인한 뒤 주문 상세 화면으로 이동하고, `FAILED`이면 `errorCode`를 표시한다. 요청자 본인만 상태를 읽을 수 있다. 접수 상태는 TTL로 7일 후 정리된다.

같은 `Idempotency-Key`와 동일 요청 본문을 다시 보내면 기존 접수 상태를 돌려준다. 같은 키로 다른 본문을 보내면 거절한다. SQS의 5분 중복 제거 기간 이후에도 주문 준비 단계의 기존 멱등성을 유지한다.

상품별 처리는 큐에 **도착한 순서**를 따른다. 서로 다른 상품은 병렬 처리될 수 있다. 같은 상품은 한 메시지 그룹에서 순차 처리되므로 1초에 100건을 접수할 수 있어도 1초에 100건 완료를 보장하지 않는다. 소비 실패는 재시도 후 DLQ로 이동하며, 최종 실패 상태는 `FAILED`가 된다. 접수 시간 기준의 전역 선착순이나 10초 이내 완료를 보장해야 한다면 별도의 접수 순번과 부하 시험이 필요하다.

## 부하 및 DynamoDB 지표

실제 주문을 생성하는 부하 명령은 명시적인 `--confirm-write-test` 옵션이 필요하다. 개발 환경의 테스트 상품과 인증 세션으로 실행한다.

```powershell
$env:ORDER_TEST_COOKIE = "__Host-sessionId=<dev-session>"
python scripts/test-order-hotdeal-capacity.py load `
  --url "https://<dev-api>/v2/orders/prepare" `
  --product-id "<dev-product-id>" --price "100" `
  --rate 100 --seconds 10 --poll-seconds 120 --confirm-write-test
```

HTTP 응답별 건수는 **접수 성공률**이다. `--poll-seconds`를 지정하면 접수된 요청의 최종 `SUCCEEDED`/`FAILED`/시간 초과 건수도 확인한다. 주문 준비 부하만으로는 결제 테이블에 쓰기가 생기지 않을 수 있다. 결제 테이블의 충돌·스로틀링 검증은 테스트 결제 공급자 환경에서 별도 결제 확정 트래픽을 실행한 시간 구간으로 조회한다.

```powershell
python scripts/test-order-hotdeal-capacity.py report `
  --env dev --region ap-northeast-2 `
  --start "2026-09-28T09:00:00Z" --end "2026-09-28T09:05:00Z" `
  --assert-clean --require-activity
```

보고 대상은 product, order, payment, inventory, queueReceipt 테이블과 각 GSI다. 보고서에는 사용 RCU/WCU, 읽기·쓰기 스로틀링, 키 범위/프로비저닝 스로틀링, `TransactionConflict`, `ConditionalCheckFailedRequests`가 포함된다. `--assert-clean`은 스로틀링 또는 트랜잭션 충돌이 있으면 실패하고, `--require-activity`는 기본 테이블에 읽기와 쓰기가 모두 0이면 실패한다. CloudWatch의 DynamoDB 지표는 1분 단위이므로 `PeakMinuteAveragePerSecond`는 10초 순간 최대치를 뜻하지 않는다. 지표 반영 지연을 고려해 시험 종료 후 잠시 기다렸다가 조회한다.

지표 조회 주체에는 `cloudwatch:GetMetricStatistics`와 대상 테이블의 `dynamodb:DescribeTable` 권한이 필요하다. 권한 오류가 나면 지표가 0이라고 해석하지 말고 조회 주체의 IAM 정책을 확인한다.

## 샤딩 판단

주문 테이블 기본 파티션 키 `id`는 주문마다 달라 기본 주문 행은 이미 여러 키로 분산된다. 상품별로 공통 갱신되는 항목은 `inventory.productId`이다. 따라서 병목이 실제로 확인되면 **재고 항목 분할**이 첫 샤딩 후보이며, 판매자 또는 상품 값으로 몰리는 주문 GSI는 별도로 검토한다. 결제 테이블은 결제 키 분포와 측정된 스로틀링을 보고 판단한다. 단순히 테이블을 On-demand로 바꾸거나 논리 샤드를 3개 만든다고 상품별 순서 및 트랜잭션 충돌이 자동으로 해결되지는 않는다.
