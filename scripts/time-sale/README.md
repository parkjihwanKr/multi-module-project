# 타임세일 주문·결제 전환

공식 판매 구간은 Promotion의 `startAt` 이상, `endAt` 미만이며 서버가 접수 시각을 검증한다.
기존 도메인 구현은 Java 17을 유지하고, 별도 운영 제어 스택의 Dispatcher/Controller는 Python 3.12 Lambda로 구성한다.
행사별 상태는 `SCHEDULED → PREPARING → READY → ACTIVE → DRAINING → CLOSED`다.

- 행사 시작 20분 전부터 미리 배포한 Burst 함수와 API/인증/행사 스냅샷을 확인한다. 아직 판매하지 않는다.
- 행사 시작 후 행사 주문은 Burst, 일반 주문은 Normal로 처리한다.
- 행사 종료 또는 결제 완료 수량의 한도 달성 시 신규 행사 접수를 막는다.
- 기존 접수 번호의 조회·재시도와 기존 주문의 결제는 원래 처리 경로를 유지한다.
- 접수/발행/결제/구매 권한 지급의 후속 작업이 끝난 뒤 CLOSED가 된다.
- 큐가 비었거나 주문 준비가 SUCCEEDED인 것만으로 결제가 완료됐다고 판단하지 않는다.
- EmojiItem은 판매 한도가 없으면 시간 종료만 적용한다. `salesLimit`은 등록 API의 선택 문자열이며
  1~999999999 범위다. 접수 슬롯은 조건부 트랜잭션으로 보호하고 확정 실패/취소 후 반환한다.
- 상품은 기존 옵션별 행사 재고를 사용한다. 예약 소진과 결제 완료 소진을 구분한다.

## 전환 방식

공개 `/v2/orders`, `/v2/payments` 경로를 유지한다. 원래 소유 스택의 Mapping 논리 ID도 유지하고,
`ApiBurstMappingApiId` 파라미터로 목적지를 인증된 Dispatcher API에 연결한다. Mapping을 삭제/재생성하지 않는다.
Dispatcher는 정상 경로/폭주 경로를 선택하고, 행사·사용자·멱등 키별 원장을 먼저 저장한다.
원장에 보존된 경로는 행사 종료 후에도 사용한다. 프런트는 `promotionId`를 전달한다.

혼합 구간은 Normal과 Burst가 함께 준비/운영되거나, 신규 Normal 주문과 이전 Burst 주문의 후속 처리가
공존하는 구간이다. HTTP 요청을 무작위 10%/90%로 나누는 Canary는 구현하지 않는다.
상품 행사 재고가 별도 풀로 배정되므로 같은 행사 주문을 일반 재고 경로로 무작위 분배하면 안 된다.

실제 빌드·릴리스 배포는 행사 전에 수행한다. 20분 전에는 검증된 릴리스를 준비·활성화하며,
그 시각에 Gradle 빌드나 CloudFormation 전체 스택 교체를 시작하지 않는다.
Scheduler는 1분마다 현재 Promotion을 재확인한다. 지연/중복 트리거는 현재 상태·기간 조건부 쓰기로 보호한다.
공식 판매 마감은 Scheduler 실행 시각이 아닌 접수 서버의 `endAt` 비교로 강제한다.
결제 Outbox의 PAYMENT_CONFIRMED/DONE 이벤트는 EventBridge Pipes로 조기 완료 평가를 촉진한다.
Stream/GSI 지연과 누락은 다음 Scheduler 실행에서 재확인한다.

관련 AWS 계약: [HTTP API Mapping](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-mappings.html),
[Scheduler 정밀도](https://docs.aws.amazon.com/scheduler/latest/UserGuide/schedule-types.html),
[EventBridge Pipes](https://docs.aws.amazon.com/AWSCloudFormation/latest/TemplateReference/aws-resource-pipes-pipe.html).

## 배포

현재 작업은 소스 변경이며 AWS 배포를 자동 실행하지 않는다. 행사 진행 중 최초 도입하지 않는다.
기존에 접수된 주문을 새 원장으로 자동 마이그레이션하지 않으므로 행사 전에 큐/재시도를 정리해야 한다.
도입 전 Session/User/Catalog와 모든 도메인 테이블이 준비되어 있어야 한다.
기존 이모지 결제 경로를 참조하는 라우터가 배포되어 있다면 행사 처리와 미완료 주문 정산을 마친다. 라우팅 스택의 `EnableLifecycle`을 `false`로 설정하고 새 라우터를 먼저 배포한 뒤 Payment 스택을 갱신해 이전 경로를 제거한다.

1. 변경된 도메인 아티팩트와 템플릿을 먼저 배포한다.
   - `scripts/deploy-order.ps1 -Burst`: 상품과 EmojiItem의 공통 폭주 접수 `/v2/orders/burst/prepare` 및 상태 조회 `/v2/orders/burst/prepare/queue/{id}`를 준비한다.
   - `scripts/deploy-payment.ps1 -Burst`: 상품 Burst 결제 경로와 GENERAL 저장소를 사용하는 일반 결제 경로를 준비한다.
   - `scripts/deploy-promotion.ps1 -EnableTimeSalePreparation true`: EmojiItem 타임세일 등록·준비를 포함한다.
   - 변경된 프런트를 배포한다. 상품과 EmojiItem 타임세일 요청을 공통 접수·조회 경로로 보낸다.
2. `config.example.json`을 복사해 실제 API ID, Alias ARN, 테이블명을 채운다. 비밀 키나 Cookie는 넣지 않는다.
   NormalOrderApiId와 BurstOrderApiId는 일반/Burst 경로를 함께 가진 동일한 V2 API ID여도 된다.
   프런트에서 Blue–Green을 사용할 때는 `deploy-blue-green.ps1 -Action DeployRouter`가 반환하는 `OrderApiId`를 `BlueGreenOrderApiId`로 설정한다. 프런트는 공개 `/v2/orders/burst/prepare`와 `/queue/{id}`를 호출하고, 타임세일 라우터가 검증을 마친 이모지 주문만 Blue–Green으로 전달한다. 접수된 요청의 조회·재시도를 위해 기존 Blue–Green API 구성을 미완료 주문 처리까지 유지한다.
   결제 API 매핑 키는 `v2/payments`다. 타임세일 라우터는 상품 주문을 `BurstPaymentApiId`의 `/burst/confirm`으로 보내고, EmojiItem 주문은 `NormalPaymentApiId`의 `/confirm`으로 보낸다.
   ProductReceiptsTableName은 일반 주문 큐가 아닌 **Burst 상품 접수** 테이블이다.
3. 백엔드 루트에서 읽기 전용 확인과 스테이징을 수행한다.

```powershell
.\scripts\time-sale\deploy-routing.ps1 -ConfigurationPath C:/private/time-sale-dev.json -Mode Check
.\scripts\time-sale\deploy-routing.ps1 -ConfigurationPath C:/private/time-sale-dev.json -Mode Deploy
```

Deploy는 Scheduler/Pipes를 비활성 상태로 만든다. 실제 AWS 환경에서 인증, 일반 주문·결제,
상품/EmojiItem 행사 접수·조회·결제·권한 지급, 행사 종료 직전 접수, 동일 키 재시도와 종료를 검증한다.
테스트 결제만 사용하고 운영 상품/실제 PG 결제를 준비 점검으로 자동 호출하지 않는다.
확인 후 다음 명령으로 소유 스택의 파라미터를 갱신하고 마지막에 Scheduler/Pipes를 켠다.

```powershell
.\scripts\time-sale\deploy-routing.ps1 -ConfigurationPath C:/private/time-sale-dev.json -Mode Activate
```

Activate는 Promotion의 RoutingState 참조 → Payment Mapping → Order Mapping → Scheduler 활성화 순서다.
RoutingState를 연결하면 Promotion 본체/분석 테이블과 해당 GSI를 온디맨드로 전환한다.
행사 접수의 실제 Promotion 재검증이 기존 1 RCU에 막히지 않도록 하는 설정이며 행사 종료 후에도 유지한다.
각 단계는 CloudFormation Change Set 완료를 기다리고 예상하지 않은 삭제/교체를 차단한다.
여러 스택 전환이 원자적이지는 않다. 중간 실패 시 신규 행사를 시작하지 말고 완료된 단계와 기존 파라미터를 확인한다.
대상 API의 기본 execute-api 엔드포인트를 비활성화해 공개 URL 우회를 막는다. 운영 도메인은 유지한다.
기존 execute-api 주소를 쓰는 클라이언트는 활성화 전에 커스텀 도메인으로 전환해야 한다.

Promotion 준비 함수는 `TimeSaleRoutingStateTableName`이 설정된 이후 준비한 행사에 `drainRequired`를 기록한다.
이 행사는 원장의 CLOSED 확인 전에는 미판매 재고를 일반 풀로 반환하지 않는다.
상품 FIFO 메시지는 서버 접수 시각/행사 ID를 보존해 종료 전 접수한 주문을 종료 후에도 처리한다.

원장·테이블·큐·소비자를 행사 종료 즉시 삭제하거나 중지하지 않는다. 원장의 CLOSED는 판매 처리 종료이며
향후 환불/웹훅을 위해 기존 결제 소비자와 도메인 저장소는 유지한다. 정상 모드 복귀는 신규 요청 라우팅의 복귀다.
첫 도입 이후 `deploy-all.ps1`로 용량/인증을 변경하는 작업과 활성 행사 운영을 동시에 수행하지 않는다.
일반 템플릿으로 되돌리면 Burst 리소스가 제거될 수 있으므로 Order/Payment는 Burst 템플릿을 유지한다.

## 검증

```powershell
python -m unittest discover -s infra/runtime/time-sale/tests -v
python -m unittest discover -s infra/cfn/order/tests -p 'test_time_sale_routing.py' -v
.\gradlew.bat :promotion:domain:promotion-domain:test :promotion:app:promotion-register-app:test :promotion:infra:promotion-register-infra:test :order:app:order-burst-prepare-app:test --offline --console=plain
```

로컬 테스트는 AWS 배포 성공, 실제 PG/Stream 지연, 목표 RPS를 보장하지 않는다.
이벤트별 완료 카운터는 원장과 같은 트랜잭션에서 한 번만 반영한다. GSI는 미완료 작업 발견에만 사용하고,
종료 판단은 강한 일관성으로 읽은 접수/완료 카운터를 사용한다. 결제 이벤트의 해당 주문을 우선 검증하고,
주기적 복구는 호출당 최대 200건을 확인하므로 실제 부하에서 적체·DLQ·복귀 시간을 관측해야 한다.
Dispatcher는 Lambda 동기 호출 한 단계를 추가한다. API Gateway의 30초 예산과 downstream 지연을 실제 부하에서 검증해야 한다.
