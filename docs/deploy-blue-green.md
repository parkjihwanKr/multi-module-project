# dev Blue/Green 주문 준비 및 결제 검증

## 배포 방식 비교

| 방식 | 전환 방법 | 장점 | 고려할 점 |
| --- | --- | --- | --- |
| Rolling | 서비스 인스턴스나 태스크를 배치 단위로 새 버전으로 교체한다. | 별도 환경 전체를 띄우는 비용을 줄일 수 있다. | 교체 중 두 버전이 공존하므로 공유 데이터와 API 계약이 호환돼야 한다. 문제가 생기면 교체된 배치를 이전 버전으로 되돌려야 한다. |
| Canary | 신규 버전에 일부 트래픽을 먼저 보내고, 관측 결과가 기준을 충족하면 나머지 트래픽을 전환한다. | 전환 초기에 장애 영향을 일부 요청으로 제한할 수 있다. | 신뢰할 수 있는 관측 구간과 승격 기준이 필요하다. 상태를 저장하는 주문 요청은 재시도와 상태 조회도 최초 접수 경로로 보내야 한다. |
| Blue/Green | 기존 경로와 신규 경로를 병렬로 준비한 뒤 진입점에서 새 요청의 목적지를 바꾼다. | 신규 경로의 연결을 미리 점검하고, 문제가 생기면 기존 경로로 새 요청을 돌릴 수 있다. | 두 경로를 동시에 운영하는 비용이 들며, 전환 전에 받은 요청과 공유 데이터의 처리 절차가 필요하다. |

Blue/Green은 두 환경을 준비하는 구조이며, Canary는 트래픽을 전환하는 방식이다. 두 환경을 준비한 뒤 Canary 방식으로 트래픽을 옮길 수도 있다. 이 프로젝트는 `Promote` 시점에 경로가 정해지지 않은 새 주문을 일괄 전환한다. [AWS 배포 전략](https://docs.aws.amazon.com/whitepapers/latest/introduction-devops-aws/deployment-strategies.html) · [AWS Canary 배포](https://docs.aws.amazon.com/whitepapers/latest/overview-deployment-options/canary-deployments.html)

## 이 프로젝트에서 Blue/Green을 선택한 이유

dev에서 기존 General 주문 경로를 유지하면서, 이모지 주문을 FIFO 큐로 접수하고 비동기로 처리하는 Best Practice 경로를 검증하기 위해 적용했다. 이번 `Prepared` 검증에서 General은 주문 준비 결과를 `HTTP 200`으로 반환했고, Best Practice는 `HTTP 202`로 먼저 접수한 뒤 별도 상태 조회를 통해 처리 결과를 확인하는 구조다. 접수 방식과 후속 처리가 함께 바뀌는 만큼, Rolling으로 같은 경로의 실행 단위를 교체하는 것보다 접수·소비 경로를 별도 스택으로 준비하고 전환 시점을 통제하는 편이 dev 검증에 적합했다. [배포 명령과 경로 구성](../scripts/burst-best-practice-emoji-item/dev-blue-green-commands.md)

- **전환 전후를 명확히 검증한다.** `Prepared`에서는 새 주문이 General로 들어가고, `Promote` 이후에는 Best Practice로 들어간다. 이 dev 검증은 정해진 부하를 신규 경로에 집중해 접수와 주문 생성 결과를 확인하는 데 목적이 있었다. Canary로 일부만 전환하면 초기 영향 범위를 줄일 수 있지만, 신규 경로에 의도한 부하를 가하려면 별도의 트래픽 제어와 승격 기준이 필요하다.
- **주문이 접수된 경로를 유지한다.** 프런트엔드는 같은 주문 준비 API를 사용하고, 라우터는 멱등성 키로 요청과 경로의 연결을 DynamoDB에 기록한다. 재시도와 상태 조회는 이 연결을 사용한다. `Rollback`이 새 주문을 General로 돌린 뒤에도 Best Practice에서 이미 접수한 주문은 해당 경로에서 계속 처리한다. [라우터 코드](../infra/runtime/emoji-order-blue-green/router.py)
- **신규 주문 복귀와 기존 작업 완료를 순서대로 처리한다.** `Rollback` 이후 `Draining`을 거쳐 `Finalize`에서 FIFO 큐와 DLQ, 미완료 주문과 재시도 기록, 결제 및 아이템 지급 상태를 점검한다. 점검을 통과하면 복원 저널을 사용해 공유 스택 설정을 원복한다. 결제 승인 등 공유 경로가 있고, 라우터는 `Promote` 이후에도 기존 접수 기록을 찾기 위해 General 테이블을 조회한다. 아래 503 조사에서 이 공유 의존성이 전환 이후에도 성능에 영향을 줄 수 있음을 확인했다. [전환 및 복원 스크립트](../scripts/burst-best-practice-emoji-item/deploy-blue-green.ps1)

## Prepared

dev에서 `POST /burst/prepare`로 이모지 주문 준비 요청을 10건 보냈다. 실행 전후 라우터 상태는 `Prepared`였다. **10건 모두 HTTP 200으로 응답했고 라우터에 `GENERAL`로 기록됐다.** 서로 다른 주문 ID 10개가 발급됐고 응답의 멱등성 키는 각 요청의 키와 일치했다.

| 요청 | HTTP 응답 | 라우터 기록 | 주문 ID 발급 | 결과 |
| ---: | --- | --- | --- | --- |
| 1 | 200 OK | GENERAL | 확인 | 성공 |
| 2 | 200 OK | GENERAL | 확인 | 성공 |
| 3 | 200 OK | GENERAL | 확인 | 성공 |
| 4 | 200 OK | GENERAL | 확인 | 성공 |
| 5 | 200 OK | GENERAL | 확인 | 성공 |
| 6 | 200 OK | GENERAL | 확인 | 성공 |
| 7 | 200 OK | GENERAL | 확인 | 성공 |
| 8 | 200 OK | GENERAL | 확인 | 성공 |
| 9 | 200 OK | GENERAL | 확인 | 성공 |
| 10 | 200 OK | GENERAL | 확인 | 성공 |

대상 이모지 ID는 `eb07214a-2838-4fa0-8c5e-9f63ac6ab0b5`, 주문별 수량은 1개, 단가는 10이다.
이 실행에는 당시 생성한 Mock 구매자와 세션을 사용했다. 기존 Mock 데이터를 재사용하도록 수정한 버전은 읽기 전용 점검까지 완료했다. 검증 범위는 주문 준비와 라우팅이다.

[테스트 시나리오](../scripts/burst-best-practice-emoji-item/prepared-general-10api.json) · [로컬 실행 결과 JSON](../build/prepared-general/1949421d7c0f41b1811ec1bcacb8961f/result.json)

## Promote 이후

`Promote` 완료 후 기존 Mock 구매자 361명으로 주문 준비 API를 호출했다. 실행 결과의 요청 ID를 DynamoDB 라우팅 기록과 대조했다. **249건(69.0%)이 Best Practice에 접수돼 주문이 생성됐고, 112건(31.0%)은 HTTP 503을 반환했다.** 발송 스크립트는 주문 준비 POST를 요청당 한 번씩 보냈으며, 첫 POST 이후 300초까지 주문 생성을 관측했다. 아래 주문 생성 건수는 모두 이 관측 시간 안에 확인됐다.

| 요청 수 | 목표 RPS | General | Best Practice · HTTP 202 | 라우팅 행 없음 · HTTP 503 | 주문 생성 확인 | HTTP 응답 p95 (초) | 주문 생성 확인 p95 (초) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 1 | 0 | 1 | 0 | 1 (100%) | 4.453 | 9.859 |
| 10 | 10 | 0 | 10 | 0 | 10 (100%) | 1.282 | 3.438 |
| 50 | 50 | 0 | 50 | 0 | 50 (100%) | 2.266 | 11.906 |
| 100 | 100 | 0 | 95 | 5 | 95 (95.0%) | 1.125 | 18.734 |
| 200 | 100 | 0 | 93 | 107 | 93 (46.5%) | 26.671 | 225.047 |
| **합계** | | **0** | **249** | **112** | **249 (69.0%)** | | |

HTTP 응답 p95는 `202`와 `503` 응답을 모두 포함한다. 주문 생성 확인 p95는 POST 발송부터 주문 조회 API에서 같은 주문 ID와 멱등성 키를 확인할 때까지의 시간이다. 성공 건만 집계하며 큐 상태와 주문 조회를 반복하는 시간도 포함한다. 200건 케이스는 100 RPS를 목표로 2초를 계획했고 실제 초별 발송은 99건, 100건, 1건이었다. 따라서 표의 RPS는 발송 목표로 해석한다. 지연 시간은 각 `requests-N.json`의 `summary.httpResponseLatency.p95Ms`와 `summary.orderVerifiedLatency.p95Ms`를 초 단위로 변환했다. [로컬 케이스별 결과](../build/promoted-order-load/bd5f715b46aa473f8b2be99306ab690b/) · [부하 테스트 집계 코드](../scripts/burst-cost-optimizer-emoji-item/load-test.py#L171)

### 전환 당시 양립 상태와 공유 DB

**부하 테스트 당시 General(Blue)과 Best Practice(Green) 스택은 함께 배포돼 있었다.** CloudFormation에서 두 스택과 라우터의 생성·삭제 시각을 대조하고, 삭제된 스택 ID로 실제 배포 파라미터와 출력을 다시 조회했다. `Promote`는 라우팅 상태를 `BestPractice`로 바꿔 경로가 정해지지 않은 새 주문을 Green으로 보냈다. 이미 경로가 정해진 주문의 재시도와 상태 조회는 해당 경로를 계속 사용한다. 이 실행에서 신규 주문이 General로 배정된 건수는 0건이었다. [라우터 경로 결정 코드](../infra/runtime/emoji-order-blue-green/router.py#L35) · [전환 스크립트](../scripts/burst-best-practice-emoji-item/deploy-blue-green.ps1#L363)

| CloudFormation 스택 | 시험 중 | 시험 이후 조회한 최종 상태 |
| --- | --- | --- |
| General `memeowhub-order-dev` | 함께 배포됨 | `DELETE_COMPLETE` |
| Best Practice `memeowhub-order-best-practice-dev` | 함께 배포됨 | `DELETE_COMPLETE` |
| 라우터 `memeowhub-order-blue-green-dev` | 함께 배포됨 | `DELETE_COMPLETE` |
| 공유 결제 `memeowhub-payment-dev` | 함께 배포됨 | `DELETE_COMPLETE` |

| 데이터 | 당시 배포 설정 |
| --- | --- |
| 주문 접수·재시도 | General은 `memeowhub-order-prepare-queue-dev`와 `memeowhub-order-prepare-retry-dev`를 사용했다. Green은 자체 `EmojiItemOrderReceiptTable`과 `EmojiItemOrderRetryTable`을 사용했다. 라우터에는 두 접수 테이블이 각각 바인딩돼 있었다. |
| Orders | General과 Green의 `OrdersTableName`, 공유 결제의 `OrderTableName`이 모두 `memeowhub-orders-dev`였다. 두 경로에서 만든 주문을 같은 주문 조회와 결제 흐름에서 처리한다. |
| Catalog | General과 Green의 `CommerceCatalogTableName`이 모두 `memeowhub-commerce-catalog-dev`였다. |
| 결제·라우팅 | 결제는 공통 `memeowhub-payments-dev`와 `memeowhub-payments-outbox-dev`를 사용했다. 주문별 경로와 `phase`는 라우터 전용 RoutingState 테이블에 기록했다. |

같은 Orders 테이블을 사용하면 한 경로의 읽기·쓰기 부하가 다른 경로와 결제에도 영향을 줄 수 있다. 두 경로가 같은 주문을 동시에 변경하거나 신규 경로가 이전 경로에서 읽기 어려운 주문 상태나 필드를 쓰는 경우에도 양립에 문제가 생길 수 있다. 이를 검증하려면 Green에서 생성한 주문을 롤백 후에도 조회·결제할 수 있는지, 같은 주문의 경합에서 상태 전이 조건과 멱등성 처리가 지켜지는지를 확인해야 한다. 이 실행에서 관측한 접수 읽기 제한과 라우팅 트랜잭션 충돌은 아래의 두 테이블에서 발생했다. [General 주문 스택](../infra/cfn/order/order.yml) · [Best Practice 주문 스택](../infra/cfn/order/best-practice-emoji-item-order.yml) · [공유 결제 스택](../infra/cfn/payment/payment.yml)

### HTTP 503 조사

라우터는 신규 요청의 경로를 정하기 전에 기존 접수 기록을 General과 Best Practice에서 순서대로 찾는다. Promote 이후에도 General의 `memeowhub-order-prepare-queue-dev`를 강한 일관성으로 조회하며, 테스트 시 이 테이블의 읽기 용량은 `PROVISIONED 1 RCU`였다. 경로를 저장하는 트랜잭션은 공통 `phase` 항목의 상태도 확인한다. `503`을 반환한 112건은 라우팅 행이 확인되지 않았고, 해당 실행 구간의 Best Practice 접수 Lambda 호출 제한은 0건이었다. [라우터 코드](../infra/runtime/emoji-order-blue-green/router.py)

| CloudWatch 1분 집계 구간 | General 접수 테이블 읽기 제한 | 라우팅 테이블 트랜잭션 충돌 | API Gateway 5xx |
| --- | ---: | ---: | ---: |
| 100건 케이스 포함 | 15 | 116 | 5 |
| 200건 케이스 | 1,039 | 27 | 107 |

CloudWatch에서 General 접수 테이블의 `ReadThrottleEvents`와 라우터 RoutingState 테이블의 `TransactionConflict`를 1분 `Sum`으로 다시 조회해 위 수치를 확인했다. **1 RCU는 General 접수 테이블에 설정된 읽기 용량이다.** 새 요청의 기존 접수 여부를 찾는 강한 일관성 읽기에서 제한이 관측됐다. RoutingState의 충돌은 `phase` 확인과 요청별 경로 저장을 수행하는 별도 트랜잭션의 지표다. 같은 구간에 공유 `memeowhub-orders-dev`의 `TransactionConflict`를 조회한 결과는 빈 시계열이어서 Orders 충돌 여부는 판단할 수 없었다. 100건 케이스가 포함된 구간에는 10건과 50건 케이스도 포함된다. 한 요청에서 제한이나 충돌이 여러 번 발생할 수 있고 현재 실패 로그는 Lambda 요청 ID만 남기므로, 112건 각각의 최종 실패 원인은 확인하지 못했다.

**추가 확인 절차**

1. dev 라우터에 실패한 단계, DynamoDB 오류 코드, Lambda 요청 ID, 주문 준비 요청 ID를 구조화 로그로 남긴다. 라우팅 트랜잭션은 재시도 횟수와 마지막 실패를 함께 남긴다.
2. `BestPractice`에서 100건·200건 케이스를 각각 다시 실행한다. 발송 시각과 초별 발송량, API 응답 및 라우팅 행을 대조하고, 같은 시간대의 DynamoDB 읽기 제한·트랜잭션 충돌, API Gateway 5xx, Best Practice 접수 Lambda 호출 제한을 모은다.
3. 같은 부하에서 General 테이블의 읽기 용량 등 조사할 조건을 한 번에 하나씩 바꾼다. `503`마다 어떤 단계에서 어떤 오류로 최종 실패했는지를 요청 ID로 연결하고, 조건을 바꾸기 전후의 오류율과 p95를 비교한다. 로그로 연결되지 않은 요청은 원인 미확정으로 집계한다.

## 롤백 검증 결과와 기준

**dev 재검증은 사전 점검에서 중단됐다.** `Status`가 `memeowhub-order-blue-green-dev does not exist`를 반환했고, `DeployRouter -CheckOnly`는 `memeowhub-payment-dev does not exist`에서 중단됐다. CloudFormation에는 새로 생성된 General 주문 스택이 `CREATE_COMPLETE`로 확인됐다. Best Practice와 라우터, 공유 결제 스택은 부하 테스트 이후 삭제된 상태였다. 이번에는 dev 주문, 결제 승인, `Rollback`, `Finalize`를 실행하지 못했다. 이전 복원 저널 보관본과 CloudFormation 삭제 이력으로는 위 부하 실행에서 실제 `Draining → General` 복귀가 이루어졌는지 확인할 수 없다.

로컬에서 AWS CLI를 모의 처리하는 `test-blue-green.ps1`은 통과했다. `BestPractice → Draining → General`, 최소 15분 대기, 큐 메시지·미해결 결제·미완료 Outbox가 있을 때의 차단, 공유 스택 원복 및 저널 보관을 테스트했다. dev 종단 간 검증에는 공유 결제 스택과 Best Practice, 라우터를 다시 준비한 뒤 아래 절차를 수행해야 한다. [로컬 롤백 테스트](../scripts/burst-best-practice-emoji-item/tests/test-blue-green.ps1#L163)

| 단계 | 절차 | 통과 기준 |
| --- | --- | --- |
| 전환 전 주문 확보 | `Status`가 `BestPractice`일 때 dev 구매자로 `POST /burst/prepare`를 호출하고 요청 ID, `Idempotency-Key`, 접수 응답을 기록한다. 가능하면 드레인 동안 완료 여부를 관찰할 수 있도록 롤백 직전에 접수한다. | `HTTP 202`, 라우팅 행 `GREEN`, 같은 요청 ID의 Best Practice 접수 기록을 확인한다. |
| 신규 주문을 General로 복귀 | 같은 복원 저널로 `restore-blue-green.ps1 -CheckOnly`를 실행한 뒤 `-NoWait`로 롤백한다. 다른 구매자 또는 신규 주문에 쓸 새 키로 주문을 준비한다. | `Phase=Draining`과 `EarliestNextTransitionAt`이 조회된다. 새 요청은 라우팅 행에 `GENERAL`로 기록된다. 이 실행과 같은 `ORDER_LINES` 설정에서는 `HTTP 200`과 주문 ID를 확인한다. `QUEUED` 설정에서는 `HTTP 202`와 후속 주문 생성을 확인한다. |
| 기존 접수 유지 | 롤백 전에 접수한 요청을 같은 구매자와 멱등성 키로 재시도하고 `GET /burst/prepare/queue/{id}`를 조회한다. | 라우팅 행이 `GREEN`으로 유지되고 상태 조회가 같은 접수 건을 반환한다. 완료 시 `SUCCEEDED`와 하나의 주문 ID를 확인한다. 접수 전에 생긴 `GREEN` 바인딩을 별도로 시험할 경우 `HTTP 409`와 `BLUE_GREEN_INTAKE_CLOSED`를 확인한다. |
| 드레인 완료 및 설정 복원 | `EarliestNextTransitionAt` 이후 같은 저널로 복귀 스크립트의 `-CheckOnly`를 실행한다. 점검을 통과하면 복귀 스크립트를 실행하고 상태와 공유 스택 설정을 조회한다. | FIFO·DLQ의 대기, 처리 중, 지연 메시지가 모두 0건이다. 미완료 주문 접수와 주문 재시도가 없으며, Best Practice 주문의 결제·결제 재시도가 정리되고 지급 대상 주문은 Outbox가 `DONE`이다. 최종 `Phase=General`, 복원 저널 보관, 저널 기준의 공유 스택 설정 원복을 확인한다. |

드레인 대기 시간은 롤백이 기록된 시점부터 최소 15분이다. 시점별 상태 출력, 요청 ID와 주문 ID, 라우팅 행, 큐 점검값, 원복 전후 설정을 한 실행의 증적으로 보관한다. [dev 배포 및 복원 명령](../scripts/burst-best-practice-emoji-item/dev-blue-green-commands.md#4-general-복귀와-공유-용량-원복) · [라우터 코드](../infra/runtime/emoji-order-blue-green/router.py) · [Finalize 점검 코드](../scripts/burst-best-practice-emoji-item/deploy-blue-green.ps1#L409)

## 결제 검증 결과와 추가 절차

- dev 배포에서 공유 `POST /v2/payments/confirm` 경로와 Toss 테스트 모드 설정을 확인했다.
- 위 실행에서 생성된 주문 249건을 기준으로 Payments와 Payment Outbox를 조회했다. 두 테이블의 해당 주문 기록은 각각 0건이었다. 이 실행은 주문 준비 부하 테스트였다.
- 별도 결제 실행 파일 `payments-1.jsonl`에 승인 시도 1건이 기록됐다. 결과는 `HTTP 409`, `ORDER-022`, `passed=false`였으며 응답의 결제·주문 상태는 비어 있었다. 이 파일에는 결제 승인 성공이 0건이며, 충돌의 상세 원인과 결제 처리량은 확인되지 않았다. [로컬 결제 실행 결과](../build/promoted-order-load/bd5f715b46aa473f8b2be99306ab690b/payments-d76209c301aa4f679591504f60d1ad80/payments-1.jsonl)
- dev 재검증에서는 dev 공유 결제 스택이 없었고 실행 환경의 `TOSS_SECRET_KEY`에 테스트 키가 설정돼 있지 않았다. dev 승인·Outbox·아이템 지급의 신규 결과는 없다. 재검증에는 테스트 키로 구성된 dev 결제 스택과 새 주문별 Toss 테스트 `paymentKey`가 필요하다. [결제 스택 배포 스크립트](../scripts/deploy-payment.ps1#L32)
- 로컬 `BurstPaymentProcessTest`는 11건 모두 통과했다. Mock PG로 승인과 Outbox 처리, 중복 요청, 실패 후 재시도를 확인했다. [Mock PG 테스트 코드](../payment/adapters/lambda-burst-confirm/src/test/java/com/memecommerce/payment/adapters/lambda/burst/confirm/BurstPaymentProcessTest.java)

| 단계 | 절차 | 통과 기준 |
| --- | --- | --- |
| 대상 주문 준비 | `BestPractice`에서 새 Mock 구매자로 1건을 준비한다. 주문 조회에서 판매 금액과 구매자를 확인한 뒤 같은 주문으로 Toss 테스트 결제창을 열어 `paymentKey`를 발급받는다. | 주문 상태 `PAYMENT_PENDING`, 주문 ID·구매자·금액 일치, dev 결제 승인 Lambda의 Toss 테스트 모드 확인. |
| 결제 승인 | 같은 구매자 세션으로 `POST /v2/payments/confirm`을 호출한다. 자동으로 확인할 때는 해당 1건의 주문 결과를 결제 실행 스크립트에 전달한다. | `HTTP 200`, `paymentStatus=SUCCEEDED`, 응답의 `orderId`와 `amount`가 테스트 주문과 일치한다. |
| 비동기 처리와 지급 | 같은 주문 ID를 기준으로 Payments와 Payment Outbox를 조회하고, 구매자 세션에서 `GET /v1/my-emoji-items`로 지급을 확인한다. | Payments `ORDER#<orderId>`가 `SUCCEEDED`, Outbox `PAYMENT_CONFIRMED#ORDER#<orderId>`가 `DONE`이며 해당 이모지가 구매자의 보유 목록에 나타난다. |
| 중복 승인 확인 | 승인 요청을 같은 구매자·주문 ID·멱등성 키로 한 번 더 보낸 뒤 결제, Outbox, 보유 목록을 확인한다. | 기존 승인 결과를 반환하고 결제와 Outbox 기록이 각각 한 건으로 유지되며 아이템이 중복 지급되지 않는다. |

결제 실행 스크립트는 기본적으로 읽기 전용이다. `$orderResults`를 새 `requests-1.json`이 들어 있는 디렉터리로 지정하고 아래 읽기 전용 확인으로 대상 주문과 금액을 조회한다. Toss 테스트 결제창에서 키를 발급받은 뒤 대화형 PowerShell에서 두 번째 명령을 실행하면 승인 결과가 JSONL에 저장된다. 이 스크립트의 성공 판정은 승인 응답까지이므로, Outbox와 아이템 지급은 위 기준으로 별도 확인한다. [결제 실행 스크립트](../scripts/burst-best-practice-emoji-item/run-promoted-payment-load.py) · [로컬 Mock PG 테스트 코드](../payment/adapters/lambda-burst-confirm/src/test/java/com/memecommerce/payment/adapters/lambda/burst/confirm/BurstPaymentProcessTest.java)

```powershell
$paymentTest = '.\scripts\burst-best-practice-emoji-item\run-promoted-payment-load.py'
python $paymentTest --order-results $orderResults --actors $actors --counts 1
python $paymentTest --order-results $orderResults --actors $actors --counts 1 --send --prompt-payment-keys
```

## 주문 테스트 재현과 증적 공유

백엔드 저장소 루트에서 PowerShell을 열고 `$actors`에 유효한 dev Mock 구매자 파일 경로를 지정한다. 아래 각 단계의 첫 명령은 읽기 전용 점검이고 두 번째 명령은 dev에 실제 주문 준비 요청을 보낸다. `Prepared` 실행 후 [전환 명령](../scripts/burst-best-practice-emoji-item/dev-blue-green-commands.md#3-양립-시작과-best-practice-전환)의 `EarliestNextTransitionAt`을 확인하고 `Promote`를 실행한 다음 후반부를 실행한다. 전체 부하 케이스는 서로 다른 구매자 361명을 사용한다. `-ActorOffset 10`은 같은 구매자 파일로 앞의 10건을 실행했을 때 해당 구매자를 건너뛰기 위한 값이다.

```powershell
$preparedTest = '.\scripts\burst-best-practice-emoji-item\test-prepared-general.py'
$orderLoad = '.\scripts\burst-best-practice-emoji-item\run-promoted-order-load.ps1'
python $preparedTest --actors $actors --check-only
python $preparedTest --actors $actors

# 라우터 Phase가 BestPractice인 상태에서 실행한다.
& $orderLoad -Actors $actors -ActorOffset 10 -CheckOnly
& $orderLoad -Actors $actors -ActorOffset 10
```

`build/`는 Git에서 제외된다. 문서의 로컬 링크는 해당 실행 결과가 있는 작업 환경에서 열 수 있다. 공유할 때는 실행 ID와 관측 구간, 라우터 상태, 요청 수와 실제 발송량, HTTP·라우팅별 집계, 주문 생성 수, p95, CloudWatch 집계 조건을 함께 남긴다. 세션 쿠키와 `paymentKey`가 없는 요약본을 보관한다.

## 면접 설명 예시

> 기존 General 주문 경로를 유지하면서 FIFO 기반의 비동기 주문 경로를 검증하고, 문제가 생기면 새 주문만 General로 되돌릴 수 있도록 Blue/Green을 적용했습니다. dev에서 전환 전에는 General, 전환 후에는 Best Practice로 주문이 접수되는 것을 확인했습니다. Promote 이후 361건 중 249건의 주문 생성을 확인했고, 112건은 503을 반환했습니다. 실패 구간에는 General 접수 테이블의 읽기 제한과 라우팅 테이블의 트랜잭션 충돌이 관측됐습니다. 결제는 공유 승인 경로와 Toss 테스트 모드 설정을 확인했고, 별도 승인 시도 1건은 409를 반환했습니다.

Mock PG 테스트를 별도로 실행한 뒤에는 실제 실행 결과에 따라 결제 승인, 재시도, Outbox 등 확인한 기능을 설명한다. 결제 처리량은 부하를 가해 측정한 경우에 보고한다.
