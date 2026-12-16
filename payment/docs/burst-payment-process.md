# Burst 주문 결제 승인

`BurstConfirmPaymentHandlerV2`는 `lambda-burst-prepare`처럼 전용 Lambda adapters 모듈, wiring 진입점, fatJar, API 경로를 가진다.

| 책임 | 위치 |
| --- | --- |
| Burst Lambda 진입점 | `:payment:adapters:lambda-burst-confirm` |
| 인증, 멱등키, JSON/DTO 검증, 표준 HTTP 응답 | 일반·Burst Lambda의 각 Handler |
| Burst 조립 진입점 | `:payment:wiring:payment-burst-confirm-wiring` |
| 주문 결제 승인 orchestration | `ConfirmOrderPaymentApplicationServiceImplV1` |
| 주문/PG 결과 검증 | `ConfirmPaymentPolicy` |
| PG 호출 계약 | `PaymentProviderGatewayServiceV1` |
| Payment/Outbox 저장 계약 | `PaymentCommandServiceV1` |
| DDB 읽기/쓰기/트랜잭션/Outbox 구현 | `PaymentQueryDdbAdapterV1`, `PaymentAtomicDdbAdapterV1`, `PaymentTxnDdbAdapterV2`, `PaymentOutboxDdbAdapterV1` |

일반·Burst Lambda는 각 모듈의 `src/main/java`에 있는 Handler를 컴파일한다. Burst jar에는 일반 `ConfirmPaymentHandlerV2`가 포함되지 않는다. Handler는 API/Contract/Wiring만 사용하고, DDB Adapter는 infra Service 내부에서 구체 타입으로 주입한다. `PaymentQueryServiceV1`이 조회 경계를 제공한다. 구현 없는 이전 V1 트랜잭션 stub과 Repository 인터페이스는 제거했다.

## API와 처리 순서

- 일반 경로: `POST /v2/payments/confirm`
- Burst 경로: `POST /v2/payments/burst/confirm`
- 인증: 기존 Session Authorizer
- 헤더: 기존 규칙을 만족하는 `Idempotency-Key`
- 본문: `orderId`, `providerCode`, `paymentKey`, 선택 `currency`(기본 KRW)
- 응답: 기존 주문 승인 필드를 유지하며 `amount`는 정수 JSON 값으로 변환한다.

1. 인증 정보와 멱등키, 입력 DTO를 검증한다.
2. Order Export 포트에서 주문 소유권과 주문 항목을 확인한다.
3. 같은 승인 키·결제 키로 주문 결제 처리를 claim한다.
4. 서버에 저장된 주문 총액으로 PG 승인을 요청한다.
5. 정책에서 PG 결과와 주문 금액을 검증한다.
6. Payment와 `PAYMENT_CONFIRMED` Outbox를 같은 DDB 트랜잭션으로 저장한다.
7. 기존 Payment Stream → SQS → Consumer 경로가 주문 결제 완료와 항목별 후속 처리를 수행한다.

Order Burst Prepare는 FIFO 접수 후 202를 반환하지만, 결제 승인은 PG 승인 결과를 동기적으로 반환한다. 새 PG 승인 큐나 별도 Payment 테이블은 만들지 않는다. 승인 후 저장 실패는 오류로 반환하며 클라이언트는 **같은 멱등키와 결제 키**로 재시도한다. 기존 PG 멱등성 및 Payment 트랜잭션의 중복 검증을 공유한다. 저장 실패만으로 승인된 결제를 즉시 취소하거나 주문을 실패로 바꾸지 않는다.

## 배포와 용량

`scripts/burst-payment/deploy-burst-payment.ps1`은 `scripts/deploy-payment.ps1 -Burst`를 호출한다. 일반 HTTP, Event, Burst HTTP jar를 빌드하고 업로드하며 `BurstConfirmArtifactKey`를 전달한다. 경로 기준 작업 디렉토리를 사용한다. 별도의 AWS Scheduler 배포나 동시 배포 제어는 추가하지 않는다.

`payment.yml`과 `burst-payment.yml`은 모두 **기존 `memeowhub-payment-dev` 스택**에 적용하는 대체 템플릿이다. 기존 테이블과 API의 리소스 소유권을 유지한다. Burst 템플릿을 적용하면 기존 `/confirm`에 새 `/burst/confirm`이 추가된다. 일반 템플릿으로 되돌리면 Burst 함수/경로/사전 준비 설정이 제거되며 일반 결제 경로가 유지된다. 따라서 Burst 기간에 사용할 클라이언트는 새 경로를 호출해야 한다.

| 설정 | 일반 | Burst |
| --- | --- | --- |
| 주문 결제 승인 함수 준비 | 기존 함수 SnapStart | 전용 Burst 함수 `live` alias Provisioned Concurrency |
| 사전 준비 수량 | 없음 | 기본 1, 예약된 사전 준비 구간에 최소 100/최대 200, 준비 구간 종료 후 1로 복귀 |
| Burst 함수 SnapStart | 해당 없음 | PC 활성화 시 비활성화, PC 비활성화 시 게시 버전 적용 |
| Outbox Stream BatchSize | 1 | 10 |
| Stream MaximumRetryAttempts | 3 | 3 |
| Stream 실패 | 배치 분할 후 전용 Standard SQS DLQ | 동일 |
| Stream DLQ 보관 | 14일 | 14일 |
| SQS 소비 동시 실행 상한 | 2 | 10 |
| Consumer Timeout | 60초 | 60초 |
| SQS VisibilityTimeout | 360초 | 360초 |
| SQS maxReceiveCount | 5 | 5 |

VisibilityTimeout 360초는 [AWS Lambda SQS 공식 문서](https://docs.aws.amazon.com/lambda/latest/dg/services-sqs-configure.html)의 함수 Timeout 6배 기준으로 정했다. 이는 실패 메시지를 다시 노출하는 대기 시간이며 PG API 호출 간격이나 별도 고정 재시도 sleep이 아니다. Outbox 큐는 기존 **Standard SQS**를 유지한다. 소비자에서 첫 실패 이후 남은 배치 항목도 partial failure로 반환한다. Standard 큐는 순서를 보장하지 않으므로 후속 처리의 멱등성은 계속 필요하다.

Outbox 소비 실패는 인프라 예외 종류에 의존하지 않고 RuntimeException을 다시 던지며 처리 상태를 재시도 가능한 `PROCESSED`로 복귀시킨다. 이전에는 일부 예외를 `FAILED`로 고정해 다음 SQS 전달이 작업을 건너뛸 수 있었다. 재시도가 소진되면 기존 SQS DLQ에서 원인을 확인한다. Stream DLQ는 Stream 실패 복구용이며 저장된 Outbox와 함께 재발행 여부를 확인한다.

## 검증

Burst Handler 테스트는 인증, 입력 검증, 멱등키, 도메인 HTTP 상태, 저장 실패 후 같은 키 재시도를 확인한다. 주문 승인 서비스 테스트는 소유권, 주문 총액, claim/PG/트랜잭션 순서, PG 실패, 금액 불일치, 저장 실패를 검증한다. 기존 대상 결제·Outbox·환불 테스트와 새 배치 실패 테스트도 실행한다.

`scripts/tests/test_burst_payment_templates.py`와 `scripts/verify-burst-templates.py`는 전용 경로/artifact/alias, 용량 설정, Stream 실패 DLQ, 일반·Burst BatchSize, SQS 소비 상한을 검증한다. 로컬 테스트와 템플릿 검증은 실제 PG 호출 및 AWS 배포를 수행하지 않는다.

최종 확인 결과: 관련 Java 테스트 40개와 템플릿 테스트 7개 통과, 일반 HTTP/Burst HTTP/Event fatJar 빌드 및 Handler 포함 검증 통과, PowerShell 문법 검사 통과, Payment 두 템플릿 cfn-lint 오류·경고 0개. DynamoDB 트랜잭션 IAM 설정은 [AWS 공식 권한 규칙](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/transaction-apis-iam.html)에 따라 개별 항목 작업 권한과 `ConditionCheckItem`으로 수정했다.
