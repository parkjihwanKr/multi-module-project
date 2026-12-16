# Burst 주문·결제 로컬 연계 테스트

실제 API URL·인증 Cookie·PG 테스트 결제 키가 없는 환경에서 실행하는 테스트다. HTTP 서버와 AWS 서비스를 배포하지 않고 API Gateway 이벤트를 실제 Lambda Handler에 전달한다.

## 검증 경로

`BurstPrepareProductOrderHandler` → 실제 접수 서비스/Receipt 저장/FIFO 메시지 직렬화 → `ConsumeBurstProductOrderQueueHandler` → 실제 주문 준비 서비스/트랜잭션 Adapter → 주문·예약·주문 Outbox 저장 → `BurstConfirmPaymentHandlerV2` → 실제 승인 서비스/Order Export claim/PG 대역 → Payment·Payment Outbox 원자적 저장 → 실제 Payment Stream Handler/SQS 직렬화 → 실제 Consumer/Order Export → 주문 PAID·예약 CONSUMED·Payment SUCCEEDED·Outbox DONE.

| 요청 | 테스트 | 주요 검증 |
| --- | --- | --- |
| 주문 동기 접수 | `BurstPrepareProductOrderSyncProcessTest` | 202 응답, QUEUED Receipt, FIFO 접수, 접수 단계에서 예약 없음, 동일 키 중복 접수 방지, 입력 검증 |
| 주문 비동기 준비 | `BurstPrepareProductOrderAsyncProcessTest`, 기존 `BurstProductOrderProcessTest` | 주문·예약·Outbox 저장, 재전달 멱등성, 재고 부족, 구매 횟수 제한, 부분 실패와 재시도 |
| 결제 동기 승인 | `BurstConfirmPaymentHandlerV2Test`, `BurstPaymentProcessTest` | 인증·DTO·HTTP 오류, 서버 주문 금액, PG 승인, 원자적 저장, 중복·충돌 키, 저장 실패 재시도 |
| 결제 비동기 처리 | `BurstPaymentProcessTest` | 실제 Stream/SQS 메시지 변환, 주문 결제 완료, 예약 소비, Outbox DONE, 발행/소비 실패 재시도 |
| 주문→결제 연계 | `BurstPaymentProcessTest` | 주문 준비 결과의 orderId를 결제 입력으로 사용, 완료·예약 소비·재전달 검증 |
| 50건/5초 | `fiftySynchronousApprovalsCompleteWithinFiveSecondsAndAllContinueAsynchronously` | 50명 주문을 먼저 준비하고, 50건 결제 승인 응답 및 Payment/Outbox 저장을 공통 5초 제한 내 완료, 이어서 50건 비동기 완료 |

## 테스트 대역과 측정 범위

- Handler, JSON 변환, Validation, ApplicationService, 정책, Payment 저장 Adapter, Order Export/Line Service 및 DDB Adapter, Stream/SQS Consumer는 실제 구현이다.
- DynamoDB/SQS SDK 호출은 메모리 대역이다. 사용되는 저장·상태·버전 조건 및 트랜잭션 원자성을 검사하지만 DynamoDB의 전체 표현식 엔진·지연·제한을 재현하지 않는다.
- 상품/사용자 조회와 PG는 대역이다. PRODUCT 주문에 사용하지 않는 구매 권한 등의 포트도 대역으로 조립한다.
- PG 대역은 같은 승인 키의 결과를 재사용한다. 테스트는 실제 PG의 멱등성을 증명하지 않는다.
- 성능 측정은 초기 조립을 마친 JVM에서 동시 실행 50개로 수행한다. PG 대역에 인위적으로 200ms를 기다리게 한다. 스레드 준비가 끝난 뒤 공통 시작 신호부터 마지막 정상 응답까지를 측정한다. 결제 Handler 내 저장 완료를 포함하며, 주문 준비 및 후속 비동기 완료 시간은 5초 측정에서 제외한다.
- 이 결과는 AWS API Gateway/Lambda 콜드 스타트, 실제 Provisioned Concurrency, 네트워크, DynamoDB/SQS 및 PG의 운영 성능을 보장하지 않는다.

## 실행

저장소 루트 PowerShell에서 실행한다.

```powershell
.\gradlew.bat :order:adapters:lambda-order-consumer-event:test :payment:adapters:lambda-burst-confirm:test --offline --no-daemon --console=plain
```

`settings.gradle`에서 주문 Consumer 프로젝트 이름을 `lambda-order-consumer-event`로 변경하므로 Gradle 경로는 물리 디렉토리 이름과 다르다. 공유 주문 fixture는 `java-test-fixtures`로 제공되며 테스트용 의존성만 추가한다.

측정 결과는 `payment/adapters/lambda-burst-confirm/build/reports/burst-process/local-payment-capacity.json`에 기록한다. 이 파일은 테스트를 다시 실행하면 갱신된다. JUnit 보고서는 각 모듈의 `build/reports/tests/test/index.html`에 생성된다.

## 재시도 수정

SQS 발행 실패 테스트에서 `PaymentOutboxProcessorServiceImplV1`이 Outbox를 `FAILED`로 전환하는 문제를 확인했다. 발행 처리는 `PENDING`만 선점하므로, 다음 Stream 전달에서 해당 이벤트를 건너뛰었다. 이제 발행 예외가 발생하면 `PROCESSING → PENDING`으로 되돌리고 원래 예외를 다시 던진다. Stream 재시도에서 다시 발행할 수 있고, 실제 성공 메시지의 소비까지 검증한다.

소비 단계의 실패는 기존 방식대로 `PROCESSING → PROCESSED`로 복귀한다. 주문이 이미 PAID/예약 CONSUMED인 상태에서 Payment 저장이 실패한 경우에도, 재전달이 예약을 다시 소비하지 않고 Payment/Outbox 완료를 이어가는지 확인한다. 이 테스트는 애플리케이션이 예외를 감지하고 복귀 처리를 실행하는 실패를 재현하며, 프로세스 강제 종료 시 복구나 실제 AWS DLQ 이동 시간은 검증하지 않는다.

## 실행 결과

로컬 실행에서 관련 테스트 77개가 통과했고, 실패와 건너뛰기는 각각 0개였다. 이 중 이번에 추가한 동기/비동기/연계 테스트는 15개다. Gradle `BUILD SUCCESSFUL`을 확인했다.

| 측정 항목 | 결과 |
| --- | --- |
| 동시 결제 호출 | 50건 |
| 인위적인 PG 대기 | 요청별 200ms |
| 50건 정상 응답·저장 완료 | 256ms (제한 5,000ms) |
| 요청별 응답 시간 P95 | 243ms |
| Payment / Payment Outbox 저장 | 각각 50개 |
| 후속 비동기 완료 | 50건 |
| 주문 최종 상태 | 50건 PAID |
| 예약 최종 상태 | 50개 CONSUMED, 예약 재고 0개, 소비 재고 100개 |

회귀 검증에는 기존 일반 결제 Handler, 주문 승인 서비스, 기존 대상 결제, Payment 이벤트 서비스·Consumer·저장 Adapter 테스트를 포함했다. 전체 빌드 로그는 `build/reports/burst-process/burst-process-tests.log`에 보관한다. 실제 API 부하 테스트와 AWS 배포는 수행하지 않았다.
