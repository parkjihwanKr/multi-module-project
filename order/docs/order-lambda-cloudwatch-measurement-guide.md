# Order Lambda 계측 근거와 CloudWatch 재확인 방법

이 문서는 [패키지 경량화 및 시작 지연 비교](order-lambda-fat-jar-size-baseline.md)의 계측 근거를 재확인하거나 다음 실험의 표본을 수집할 때만 사용하는 보조 자료다. 쿼리를 실행하는 행위가 최적화는 아니다. 비교 결과를 읽는 데 필요한 수치는 원래 문서에 있으며, 운영자가 같은 수치를 재현할 수 있도록 원시 표본과 조회 방법만 이곳에 분리했다.

## 기존 계측 표본

아래 초기화 4건은 Mapper 계측을 추가한 현재 구성의 기준선이다. 그 아래 복원·요청 실행 4건은 General fat JAR 접수 버전 `1`의 표본이다. 초기화 표본과 복원 표본은 서로 다른 실행 단계의 기록이며, 재사용 적용 전후 비교가 아니다.

| `INIT_START` 표본 | 접수 핸들러 Mapper (µs) | General Wiring Mapper (µs) | 초기화 시간 (`Init Duration`, ms) |
| --- | ---: | ---: | ---: |
| 1 | 459,540 | 159 | 2,203.04 |
| 2 | 458,758 | 151 | 2,145.52 |
| 3 | 501,976 | 210 | 2,405.86 |
| 4 | 499,707 | 204 | 2,434.57 |

## 복원 및 요청 실행 시간

General 폭주 접수 표본 1~4는 ZIP·Layer 미적용 fat JAR의 접수 Lambda 버전 `1`에서 수집했다.

| 표본 | 측정 대상 | Lambda 요청 ID | 주문 접수 ID | 접수 로그 `elapsedMs` | 복원 시간 (`Restore Duration`, ms) | 요청 실행 시간 (`Duration`, ms) |
| --- | --- | --- | --- | ---: | ---: | ---: |
| 1 | General 폭주 접수 | `f11ae297-4286-47b8-bb88-2957919e1e78` | `e761f298-eae2-41ef-bfbd-c5c499e510d1` | 1,347 | **168.48** | **1,377.25** |
| 2 | General 폭주 접수 | `265cb92f-3d1f-4f96-84c4-22660b4c329e` | `02ceec87-aeb6-4944-a951-cf102082ee50` | 1,390 | **267.73** | **1,416.68** |
| 3 | General 폭주 접수 | `ccb6d19a-9acc-4c8e-888f-447ba39eaec7` | `a56bc327-fb51-4f28-90d8-c034edac1f42` | 1,520 | **331.52** | **1,553.75** |
| 4 | General 폭주 접수 | `ac360ab0-089e-4561-a7ec-d35efec99542` | `45651a8e-51f4-4145-b1df-8382c4714006` | 3,020 | **668.06** | **3,069.89** |

일반 주문 준비는 [1번 메모리 조정](order-lambda-fat-jar-size-baseline.md#1-메모리-조정)의 별도 함수 참고값이다. 폭주 접수의 패키징 효과는 동일 폭주 함수의 변경 전후 `REPORT`로 비교한다.

## 조회하는 이유와 사용 순서

| 확인 목적 | 사용할 로그 | 확인할 내용 |
| --- | --- | --- |
| 현재 Mapper 생성 비용을 다시 계산한다. | 새 버전 게시 시 Mapper 계측 로그와 `INIT_REPORT` | 같은 초기화에서 Mapper 두 생성 구간과 전체 초기화 시간을 연결한다. |
| 사용자 호출에서 복원과 실행을 구분한다. | `RESTORE_REPORT`, 요청별 `REPORT` | 같은 요청 ID의 복원 시간과 요청 실행 시간을 기록한다. 복원 시간은 한 번만 집계한다. |
| 과거 수치와 비교할 새 표본을 확보한다. | 함수별 로그 그룹·게시 버전·요청 시각 | 메모리·패키지·런타임·아키텍처·부하가 같은지 먼저 확인한다. |

**CloudWatch 조회**

배포 후 접수·소비 Lambda의 로그 그룹에서 아래 CloudWatch Logs Insights 쿼리로 Mapper 생성 시간을 확인한다. SnapStart를 사용하는 함수는 새 버전 게시 시점의 로그도 조회 범위에 포함한다.

```sql
fields @timestamp, @log, @message
| filter @message like /event=order_jackson_mapper_init/
| parse @message /component=(?<component>\S+) durationMicros=(?<durationMicros>\d+)/
| stats count(*) as samples, pct(durationMicros, 50) as p50Micros,
        pct(durationMicros, 95) as p95Micros by @log, component
```

**요청 실행 시간 (`Duration`)과 SnapStart `Restore Duration` 조회**

1. 서울 리전(`ap-northeast-2`)의 **CloudWatch → Logs Insights**에서 `/aws/lambda/memeowhub-order-dev-BurstPrepareEmojiItemOrderLine-<실제 접미사>` 로그 그룹을 선택한다.
2. General 이모지 주문 폭주 접수 API를 호출한 시간대를 조회 범위로 잡는다. 저장소의 General 폭주 템플릿에서 API Gateway `POST /burst/prepare` 라우트는 접수 함수의 `live` 별칭으로 연결된다. 실제 배포에서 `live`가 가리키는 게시 버전과 해당 버전의 SnapStart 활성 상태를 Lambda 콘솔에서 확인한다. [General 폭주 라우트 정의](../../infra/cfn/order/order.yml)
3. 아래 쿼리의 `@duration`은 요청 실행 시간(ms)이며, `restoreDurationMs`는 복원이 발생한 호출에 표시된다. `@logStream`에서 게시 버전을 확인하고, 복원 표본만 조회할 때는 `parse` 다음 줄에 `| filter ispresent(restoreDurationMs)`를 추가한다. `REPORT`가 0건이면 조회 시간대와 실제 호출 대상 함수·별칭을 확인한다. [AWS SnapStart 모니터링](https://docs.aws.amazon.com/lambda/latest/dg/snapstart-monitoring.html)

```sql
fields @timestamp, @logStream, @requestId, @duration, @message
| filter @type = "REPORT"
| parse @message /\sRestore Duration: (?<restoreDurationMs>[0-9.]+) ms/
| display @timestamp, @logStream, @requestId, @duration, restoreDurationMs
| sort @timestamp desc
| limit 50
```

## 기존 표본에서 확인한 변동과 다음 계측

General fat JAR 접수 Lambda 버전 `1`의 복원 호출 4건을 집계했다. P50은 중앙값이며, 표본 4건의 순위 올림 방식 P95는 최대값과 같다.

| 측정값 | 표본 수 | P50 (ms) | P95 (ms) | 범위 (ms) |
| --- | ---: | ---: | ---: | ---: |
| SnapStart `Restore Duration` | 4 | 299.63 | 668.06 | 168.48–668.06 |
| 요청 실행 시간 (`Duration`) | 4 | 1,485.22 | 3,069.89 | 1,377.25–3,069.89 |
| 접수 핸들러 로그 `elapsedMs` | 4 | 1,455.00 | 3,020.00 | 1,347–3,020 |

| 점검 대상 | 관측 결과 | 다음 계측 |
| --- | --- | --- |
| SnapStart 복원 | 같은 게시 버전과 아이템을 사용한 표본 3·4에서 복원 시간은 331.52 → 668.06 ms로 336.54 ms 늘었다. 두 주문은 상세 조회까지 성공했다. | fat JAR과 ZIP에 동일 부하를 주고 게시 버전별 전체 호출 수, 복원 호출 수, 개별 복원 시간과 P50을 기록한다. |
| 접수 핸들러 실행 | 표본 3→4에서 Lambda `Duration`은 1,516.14 ms, 핸들러 `elapsedMs`는 1,500 ms 늘었다. 함수 실행 지연이 접수 핸들러 안에서도 관측됐다. | 접수 ID로 DynamoDB 접수 트랜잭션, 재시도 작업 조회·획득, SQS 발행, 접수 상태 갱신의 구간 시간을 연결한다. [General 큐 접수 구현](../infra/order-prepare-infra/src/main/java/com/memecommerce/order/infra/prepare/queue/EmojiItemOrderQueueServiceImplV1.java#L38) |
| Jackson·Validator·Wiring 초기화 | Mapper 두 구간의 합이 전체 초기화 시간의 약 20.5~21.4%였다. 두 번째 Mapper 생성은 최대 0.21 ms였고, Validator 생성과 Wiring 조립 시간은 미측정이다. | 현재 재사용을 유지하고 Validator 생성과 Wiring 조립에 계측을 추가한다. 버전 게시 시 `Init Duration`과 대조한다. |
| 외부 의존성 | JAR 크기 감소는 로컬에서 실측했다. 복원 표본 4건은 같은 fat JAR 버전에서 수집됐다. | ZIP 배포 후 동일 소스·메모리·런타임·SnapStart·부하 조건에서 `Init Duration`, `Restore Duration`, 요청 실행 시간 (`Duration`)을 다시 측정한다. |

**판정.** 접수 핸들러의 구간별 계측과 ZIP 배포 후의 동일 조건 비교를 우선한다. 표본 4는 복원과 요청 처리 양쪽에서 지연이 늘었다. 복원 표본과 접수 내부 계측을 같은 호출에 연결하면 두 구간의 변동을 각각 추적할 수 있다.
