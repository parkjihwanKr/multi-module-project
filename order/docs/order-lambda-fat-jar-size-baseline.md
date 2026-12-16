# Order Lambda fat JAR 경량화 및 시작 지연 비교

최초 크기 기준선은 `order/adapters/<어댑터>/build/libs`의 기존 Shadow JAR 12개의 실제 파일 크기로 잡고, 파일명을 로컬 Order 배포 스크립트와 대조했다. 이후 확보한 배포·CloudWatch 실측과 Best Practice 로컬 빌드 결과는 각 절에 별도로 기록했다. 현재 AWS 상태를 새로 조회한 결과는 아니다.

## 이 문서에서 확인할 내용

이 문서는 주문 Lambda의 배포 파일에서 불필요한 의존성과 SDK 중복을 줄이고, 실제 요청 실행 시간이 어떻게 달라졌는지 확인한 기록이다. **파일이 작아진 결과와 API가 빨라진 결과는 별도로 판단한다.**

| 실무에서 확인할 질문 | 현재 확인된 결과 | 해석 범위 |
| --- | --- | --- |
| 배포 파일이 실제로 줄었나? | 로컬 폭주 접수 JAR은 26.95 → 17.27 MiB, 소비 JAR은 27.76 → 18.13 MiB로 줄었다. | 같은 실험의 v0·v2 산출물 비교다. 전체 12개 어댑터의 절감률은 아니다. |
| 일반 주문 준비가 빨라졌나? | General `POST /prepare`의 실행 시간 중앙값은 1,699.14 → 1,327.59 ms, HTTP 응답은 4,398.50 → 3,453.50 ms였다. | fat JAR v26과 ZIP + Layer v27의 호출 각 4건에서 관측했다. 운영 P95나 Layer만의 개선율은 아니다. |
| 메모리를 올릴 근거가 있나? | 동일 최적화 패키지의 2,048 MB 표본은 1,536 MB보다 요청 실행 시간이 14.4% 짧고 과금 기준 사용량은 약 15.3% 컸다. | 구성별 1건이다. dev 실측 설정과 향후 상향 계획을 구분한다. |
| Best Practice도 같은 패키징을 쓰나? | 함수 ZIP 2개 + 공유 SDK Layer 빌드·업로드 코드와 템플릿을 연결하고 로컬 빌드를 확인했다. | AWS 배포 및 배포 후 성능 측정은 아직 수행하지 않았다. |

### 지표와 버전 읽는 법

| 표기 | 의미 |
| --- | --- |
| fat JAR | 함수 코드와 의존성을 하나로 합친 JAR 파일이다. |
| 함수 `lib/` ZIP | 함수 JAR과 개별 라이브러리 JAR을 `lib/`에 담은 배포 파일이다. ZIP이라는 형식만으로 성능 개선을 보장하지 않는다. |
| 공유 SDK Layer | 함수 ZIP에서 분리한 AWS SDK JAR을 `java/lib/`에 담아 여러 함수가 함께 사용하는 패키지다. 그룹 업로드 합계에는 한 번만 더한다. |
| 초기화 시간 (`Init Duration`) | 실행 환경의 초기화 시간이다. 이 문서의 SnapStart 초기화 표본은 버전 게시 시 로그에서 수집했다. |
| 복원 시간 (`Restore Duration`) | SnapStart 실행 환경 복원 시간이다. 요청 실행 시간과 별도 구간이다. |
| 요청 실행 시간 (`Duration`) | 핸들러가 이벤트를 처리한 시간이다. `Init Duration`과 다르므로 이름을 바꾸거나 두 값을 합쳐 쓰지 않는다. |
| 과금 시간 (`Billed Duration`) | 해당 호출에서 AWS가 과금 대상으로 집계한 시간이다. 요청 실행 시간과 같은 값으로 간주하지 않는다. |
| 과금 복원 시간 (`Billed Restore Duration`) | 복원 시간 중 과금 대상인 구간이다. `Restore Duration` 전체와 구분한다. |
| HTTP 응답 시간 | 호출자가 HTTP 응답을 받기까지의 시간이다. Lambda 요청 실행 시간과 다른 지표다. |
| 과금 기준 사용량 | 설정 메모리(GB) × 과금 시간(초)로 계산한 GB·초다. 최대 사용 메모리나 실제 청구 금액을 뜻하지 않는다. |
| v0 → v1 → v2 | 로컬 경량화 실험 단계다. v0는 미적용, v1은 Apache·Netty 제외, v2는 미사용 Wiring도 제거한 구성이다. |
| 게시 버전 v20~v27 | AWS Lambda 게시 버전이다. 로컬 경량화 단계의 v0~v2와 다른 번호다. |
| 최초 기준선 / 로컬 비교 / AWS 실측 | 서로 다른 기록이다. 최초 기준선과 후속 비교 빌드는 클래스 수가 일부 다르므로 같은 빌드의 전후 값으로 간주하지 않는다. |
| 미측정 | 비교 수치나 신규 반영 기록을 확보하지 못한 항목에 공통으로 사용하는 표기다. 기존 구성 유지·미적용 여부는 각 항목의 설명에서 구분한다. |

로그 지표의 정의는 [AWS Java Lambda 로그 설명](https://docs.aws.amazon.com/lambda/latest/dg/java-logging.html)과 [SnapStart 모니터링](https://docs.aws.amazon.com/lambda/latest/dg/snapstart-monitoring.html)을 따른다. 본문의 지표명은 위 표를 기준으로 통일한다. 원본 로그의 필드명과 CloudWatch 쿼리의 변수명은 재현을 위해 그대로 유지한다.

[Order CI 빌드·업로드](../../.github/workflows/order-adapters.yml#L109) · [로컬 Order 배포](../../scripts/deploy-order.ps1#L93) · [Cost Optimizer 및 Best Practice 업로드](../../scripts/burst-cost-optimizer-emoji-item/deploy-order.ps1#L81)

## 어댑터별 측정값

업로드 크기는 JAR 파일의 실제 길이다. 압축 해제 크기는 아카이브 엔트리의 비압축 크기 합계다. 클래스 수에는 JAR에 포함된 의존성의 `.class`도 포함된다. MiB는 1,048,576바이트 기준이다.

| 어댑터 | 업로드 파일 | 업로드 바이트 | 업로드 MiB | 압축 해제 MiB | 클래스 수 |
| --- | --- | ---: | ---: | ---: | ---: |
| `lambda-consumer-event` | `lambda-order-consumer-event-0.0.1-SNAPSHOT-all.jar` | 23,364,030 | 22.28 | 63.44 | 13,264 |
| `lambda-burst-prepare` | `lambda-burst-prepare-0.0.1-SNAPSHOT-all.jar` | 22,519,069 | 21.48 | 60.36 | 12,842 |
| `lambda-create` | `lambda-order-create-0.0.1-SNAPSHOT-all.jar` | 18,623,431 | 17.76 | 49.38 | 10,706 |
| `lambda-prepare` | `lambda-order-prepare-0.0.1-SNAPSHOT-all.jar` | 18,520,036 | 17.66 | 49.18 | 10,637 |
| `lambda-cancel` | `lambda-order-cancel-0.0.1-SNAPSHOT-all.jar` | 18,512,812 | 17.66 | 49.17 | 10,646 |
| `lambda-refund` | `lambda-order-refund-0.0.1-SNAPSHOT-all.jar` | 18,303,254 | 17.46 | 48.68 | 10,539 |
| `lambda-delivery-webhook` | `lambda-delivery-webhook-0.0.1-SNAPSHOT-all.jar` | 12,916,668 | 12.32 | 32.50 | 7,441 |
| `lambda-delivery` | `lambda-delivery-0.0.1-SNAPSHOT-all.jar` | 12,783,390 | 12.19 | 32.21 | 7,338 |
| `lambda-fulfillment` | `lambda-fulfillment-0.0.1-SNAPSHOT-all.jar` | 12,762,532 | 12.17 | 32.17 | 7,318 |
| `lambda` | `lambda-order-adapters-0.0.1-SNAPSHOT-all.jar` | 12,415,974 | 11.84 | 32.01 | 7,044 |
| `lambda-stream-event` | `lambda-order-stream-event-0.0.1-SNAPSHOT-all.jar` | 12,008,588 | 11.45 | 31.16 | 6,753 |
| `lambda-query` | `lambda-order-query-0.0.1-SNAPSHOT-all.jar` | 11,242,571 | 10.72 | 28.70 | 6,289 |

## `lib/` ZIP 적용 전후 비교

이모지 주문 폭주의 우선 비교 대상은 `lambda-burst-prepare`(접수·상태 조회·발행 복구)와 `lambda-consumer-event`(큐 소비·DLQ 대조)다. Cost Optimizer와 Best Practice는 두 산출물을 같은 배포 스크립트에서 빌드한다.

- 같은 소스 리비전에서 fat JAR과 `lib/` ZIP을 빌드하고 각각의 업로드 바이트, SHA-256, S3 키, Lambda 게시 버전을 기록한다. 변경 전 비교용 JAR은 새 빌드로 확보한다.
- 메모리, 런타임·아키텍처, SnapStart, 부하 조건, API 진입점을 고정한다. 패키징 변경만 비교할 때는 Layer를 함께 도입하지 않는다.
- 각 함수에서 일반 콜드 스타트의 `Init Duration`과 SnapStart의 `Restore Duration`을 해당 구성에 맞춰 수집한다. 접수 P95, 소비 실행 시간, 주문 확인 시간도 함께 기록한다. 파일 크기는 배포 기준선이며, 콜드 스타트 개선 여부는 배포 후 관측으로 판정한다.

## Order 콜드 스타트 개선 방안 8가지

아래 항목은 [AWS re:Post의 Lambda 콜드 스타트 문제 해결 가이드](https://repost.aws/ko/knowledge-center/lambda-cold-start)를 참고해 Order 모듈에 적용할 방안으로 정리했다.

아래 표는 8가지 검토 항목의 개요다. 실제 변경·유지 여부와 측정 결과는 뒤의 항목별 설명을 따른다.

| 항목 | Order 적용 방안                                                                                                                                          |
| --- |------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1. 메모리 조정 | 일반 주문 준비에서 **1,536 MB**와 **2,048 MB**를 비교했고, General 기본값은 **1,536 MB**를 유지했다.                                                                        |
| 2. 배포 패키지 경량화 | `:order`의 배포 대상 Lambda 어댑터 12개 모두에서 AWS SDK의 Apache·Netty HTTP 클라이언트를 제외했다. 폭주 접수·소비 어댑터에서는 미사용 Product CRUD Wiring도 제거했다.                           |
| 3. 초기화 코드·외부 의존성 최적화 | `:platform:json`의 공통 Jackson Mapper 설정과 접수 핸들러의 Mapper·Hibernate Validator 재사용을 유지했다. Mapper 생성은 현재 구성에서 계측했고, Validator 생성과 서비스 조립 비용은 추가 계측이 필요하다. |
| 4. 복잡한 시작 작업 분리 | 이모지 폭주 접수와 상태 조회가 각 유스케이스에 필요한 의존성만 조립하도록 분리했다. 배포 JAR에서 핸들러 초기화를 확인했다. Lambda 시작 시간은 배포 후 비교한다.                                                     |
| 5. 데이터 연결 재사용 | Order에는 RDS 대신 DynamoDB가 적용된다. Wiring과 `platform:aws:ddb`에서 실행 환경별 DynamoDB SDK·HTTP 클라이언트를 재사용하고, SQS 클라이언트도 재사용한다.                                 |
| 6. Provisioned Concurrency·SnapStart | 개발 환경의 이모지 주문 경로는 게시 버전과 `live` 별칭의 SnapStart를 유지한다. 복원 지연이 운영 목표를 벗어나면 Provisioned Concurrency를 별도 함수 버전에서 비교한다. 두 기능을 같은 버전에 함께 적용할 수 없다.          |
| 7. 공통 의존성의 복잡성 관리 | 백엔드 Gradle 공통 설정에서 AWS SDK BOM과 Apache·Netty·DynamoDB Enhanced 제외 규칙을 통일했다. General 수동 배포에서 Order 함수가 AWS SDK Layer를 공유한다.                           |
| 8. Java `lib/` ZIP 구조 | 폭주 접수·큐 소비의 ZIP을 검증했다. General 수동 배포에서 함수 ZIP 11개와 공유 SDK Layer ZIP 1개를 업로드한다.                                                                       |

[Java 패키징](https://docs.aws.amazon.com/lambda/latest/dg/java-package.html) · [Java Layer](https://docs.aws.amazon.com/lambda/latest/dg/java-layers.html) · [SnapStart 런타임 훅](https://docs.aws.amazon.com/lambda/latest/dg/snapstart-runtime-hooks-java.html)

## 개선 방안 1-8 결과

각 항목은 **문제점 → 해결 방안 → 해결 과정 → 결과** 순서로 읽는다. 기존 동작을 유지한 경우와 신규 변경, 계측 결과를 구분했다. 아래 수치는 기존 기록을 재구성한 것이며 새 AWS 측정값을 추가한 것은 아니다.

### 1. 메모리 조정

#### 문제점

일반 주문 준비에서 메모리를 늘리면 지연이 줄어드는지, 시간 단축이 메모리 증가에 따른 사용량을 상쇄하는지 확인할 근거가 필요했다. 최대 메모리 사용량만으로 적정 메모리를 판단하지 않는다.

#### 해결 방안

같은 최적화 패키지에서 메모리만 1,536 MB와 2,048 MB로 바꿔 비교한다. 요청 실행 시간, 복원 시간, 과금 시간과 과금 기준 사용량을 함께 본다.

#### 해결 과정

`POST /v2/orders/prepare`는 메모리 설정과 패키지 경량화 전후의 Lambda 지연을 살펴보는 대표 사례다. `PrepareOrderLineHandler`의 dev 함수 `prepare-order-line-adapters-dev:live`에서 사용자 제공 CloudWatch 로그로 **1,536 MB**, 게시 버전 **20**, Java 17 런타임 `java:17.AmazonLinux2.v139`의 SnapStart 복원 표본 1건을 확인했다. 복원 시간 **690.37 ms**, 요청 실행 시간 **3,575.05 ms**, 과금 시간 **3,753 ms**였다. 요청 ID는 `09563bd6-0da1-478a-9b17-e7217ca8c99a`다.

측정은 [Order 배포 스크립트 `deploy-order.ps1`](../../scripts/deploy-order.ps1)에 정의된 인프라 조건을 기준으로 진행한다. 두 구성에는 동일한 배포 조건을 적용하고 `PrepareOrderLineHandler`의 메모리만 비교표에 명시된 값으로 설정한다.

최적화 후의 1,536 MB·2,048 MB 구성은 같은 패키지를 사용한 메모리 비교다. 아래 표에 전달받은 CloudWatch 결과를 기록했다. 미최적화 버전 20은 별도 참고값이다.

패키지 최적화의 단계와 산출물 크기는 `경량화 v2`를 의미하며, [2번 배포 패키지 경량화](#2-배포-패키지-경량화)를 참고한다. 최적화 후 두 구성은 동일 패키지를 사용해 메모리 차이를 비교한다.

구성별 호출은 1건이다. 버전 21과 22가 메모리 비교 대상이고, 버전 20은 패키지 최적화 전의 참고값이다.

#### 결과

| 비교 항목 | 1,536 MB · 패키지 미최적화 (기존 표본) | 1,536 MB 유지 + 패키지 최적화 | 2,048 MB 상향 + 패키지 최적화 |
| --- | --- | --- | --- |
| Lambda 게시 버전 | 20 | 21 | 22 |
| 표본 수 | 1 | 1 | 1 |
| 초기화 시간 (`Init Duration`, ms) | 미측정 | 미측정 | 미측정 |
| 복원 시간 (`Restore Duration`, ms) | 690.37 | 654.71 | 620.06 |
| 요청 실행 시간 (`Duration`, ms) | 3,575.05 | 3,599.51 | 3,082.90 |
| 과금 시간 (`Billed Duration`, ms) | 3,753 | 3,769 | 3,258 |
| 최대 메모리 사용량 (`Max Memory Used`, MB) | 178 | 178 | 180 |

**결론 — 현재 주문 준비 API의 기본값은 1,536 MB를 유지한다.** 패키지 경량화 v2 기준에서 2,048 MB 표본은 복원 시간이 34.65 ms(5.3%), 요청 실행 시간이 516.61 ms(14.4%) 짧았다. 최대 메모리 사용량은 178~180 MB였고, 메모리와 과금 시간으로 계산한 과금 기준 사용량은 약 5.65 → 6.52 GB·초(약 15.3% 증가)였다. 각 구성 1건의 결과이므로, 운영에서 응답 지연이 중요하다면 동일 조건 반복 측정에서 개선이 재현될 때 2,048 MB를 적용한다.

**과금 기준 사용량은 메모리 용량 자체가 아니다.** 이 문서에서는 `설정 메모리(MB) ÷ 1,024 × 과금 시간(ms) ÷ 1,000`으로 계산한 GB·초를 사용한다. 최대 메모리 사용량 178~180 MB를 곱하는 계산이 아니다.

| 메모리 구성 | 계산 | 과금 기준 사용량 |
| --- | --- | ---: |
| 1,536 MB | 1.5 GB × 3.769초 | 5.6535 GB·초 |
| 2,048 MB | 2 GB × 3.258초 | 6.5160 GB·초 |

이번에는 설정 메모리가 33.3% 늘고 과금 시간이 약 13.6% 줄어, 곱인 사용량은 약 15.3% 늘었다. 메모리를 늘리면 사용량이 항상 증가하는 것은 아니다. 과금 시간이 25% 이상 줄면 이 두 메모리 구성의 GB·초는 같아지거나 줄 수 있다. 이 값은 로그로 계산한 사용량이며 실제 청구 금액을 측정한 값은 아니다. [AWS Lambda 과금 기준](https://aws.amazon.com/lambda/pricing/)

### 2. 배포 패키지 경량화

#### 문제점

사용하지 않는 HTTP 클라이언트와 Product CRUD Wiring의 전이 의존성이 JAR에 들어가 업로드 용량과 클래스 수를 늘렸다.

#### 해결 방안

Order 어댑터 12개에서 Apache·Netty HTTP 클라이언트를 제외하고, 폭주 접수·큐 소비에서는 미사용 Product CRUD Wiring도 제거한다.

#### 해결 과정

동일 작업 트리에서 v0는 미적용, v1은 HTTP 클라이언트 제외, v2는 미사용 Wiring까지 제거한 구성으로 각각 Shadow JAR을 빌드했다. 전후 산출물이 확보된 폭주 두 어댑터의 업로드 크기·압축 해제 크기·클래스 수를 비교하고, 제공된 S3 업로드 로그도 대조했다.

#### 결과

| 비교 항목 | v0 · 경량화 전 | v1 · Netty·Apache 제외 | v2 · 클래스·의존성 최적화 |
| --- | --- | --- | --- |
| 적용 내용 | 배포 패키지 경량화 미적용 | Gradle에서 Netty·Apache HTTP 클라이언트 제외 | v1 유지. 미사용 Product CRUD Wiring 의존성 제거로 전이 의존성과 클래스 수 축소 |
| 접수 JAR 업로드 크기 (MiB) | 26.95 | 21.48 | 17.27 |
| 소비 JAR 업로드 크기 (MiB) | 27.76 | 22.28 | 18.13 |
| 접수 JAR 압축 해제 크기 (MiB) | 72.13 | 60.36 | 47.87 |
| 소비 JAR 압축 해제 크기 (MiB) | 75.21 | 63.44 | 51.11 |
| 접수 JAR 전체 `.class` 수 | 16,405 | 12,843 | 10,387 |
| 소비 JAR 전체 `.class` 수 | 16,827 | 13,265 | 10,854 |
| 소비 JAR의 S3 SDK 클래스 | 2,274 | 2,274 | 0 |

v0·v1·v2는 동일 작업 트리의 로컬 Shadow JAR 실측이다. v0·v1은 Product CRUD Wiring을 포함한 상태에서 Netty·Apache 제외 여부만 달리했다. v2는 두 HTTP 클라이언트 제외를 유지하고 미사용 Product CRUD Wiring을 제거했다. `.class` 수는 JAR 내 엔트리 기준이며, 시작 지연은 동일 배포 조건의 AWS 로그로 확인한다.

프로젝트에서 사용하는 AWS SDK for Java 2.x에서 Netty는 비동기 HTTP 전송을, 
Apache HttpClient는 동기 HTTP 전송을 담당한다. 
Notification은 SQS로 알림 이벤트를 비동기 처리하며, 
Lambda 내부의 DynamoDB 호출에는 동기 UrlConnectionHttpClient를 사용한다. 
필요한 SDK 호출을 이 클라이언트로 처리할 수 있으므로, 
Lambda 배포 패키지에 포함되는 전이 의존성을 줄이기 위해 공통 Gradle 설정에서 AWS SDK의 netty-nio-client와 apache-client를 제외했다.

사용자 제공 `deploy-order.ps1` S3 업로드 로그 기준. 소비 JAR의 `HeadObject` 크기 19,012,721바이트는 v2 로컬 산출물과 일치한다. 같은 로그의 폭주 접수 JAR은 23,844,909바이트로 로컬 v2 산출물(18,104,324바이트)과 다르다. 이 크기는 Netty·Apache 제외만 해제한 예비 빌드와 일치하지만, 업로드 로그만으로 S3 객체의 클래스 구성은 확정할 수 없다.

**결론.** `:order` 모듈의 배포 대상 Lambda 어댑터 12개 모두에 배포 패키지 경량화를 적용했다. 경량화 전후의 로컬 JAR 크기가 모두 기록된 두 어댑터 중 업로드 크기 감소가 가장 큰 곳은 이모지 주문 폭주 접수(`lambda-burst-prepare`)였다. 26.95 MiB에서 17.27 MiB로 **9.68 MiB(35.9%)** 줄었다. 큐 소비(`lambda-consumer-event`)는 27.76 MiB에서 18.13 MiB로 9.63 MiB(34.7%) 줄었다.

일반 주문 준비 API의 1,536 MB 표본에서 SnapStart 복원 시간은 690.37 ms에서 654.71 ms로 35.66 ms 줄었고, 요청 실행 시간은 3,575.05 ms에서 3,599.51 ms로 24.46 ms 늘었다. 지연 비교는 구성별 1회 표본이므로 경량화에 따른 콜드 스타트 개선 여부는 반복 측정이 필요하다.

### 3. 초기화 코드·외부 의존성 최적화

#### 문제점

Mapper·Validator 재사용은 기존부터 적용돼 있었지만, 생성·모듈 등록 구간의 시작·종료 시간 로그가 없었다. 따라서 **계측 전은 미측정**이며, 재사용을 적용해서 얼마나 빨라졌는지는 기존 로그로 소급 계산할 수 없다. 이전 Lambda의 전체 초기화 로그가 있더라도 Mapper 생성 비용만 분리할 수는 없다.

#### 해결 방안

재사용은 유지하고 초기화 구간별 비용을 측정해 다음 최적화 대상을 찾는다. 비용이 큰 구간이 확인되면 불필요한 조립·의존성을 한 가지씩 줄인 뒤 같은 조건에서 재측정한다. 현재 계측 결과를 재사용 적용 전후의 개선율로 해석하지 않는다.

초기화 코드는 공통 [`JsonMapperFactory.defaultMapper()`](../../platform/json/src/main/java/com/memecommerce/platform/json/JsonMapperFactory.java#L13) 설정을 사용한다. [폭주 접수 핸들러](../adapters/lambda-burst-prepare/src/main/java/com/memecommerce/order/adapters/lambda/burst/prepare/BurstPrepareOrderLineHandler.java#L43)의 Mapper·Validator는 실행 환경 안에서 재사용한다.

#### 해결 과정

아래 표에 기존의 최적화 절차와 계측 후 결과를 통합했다. 최적화 방법에는 이미 수행한 작업과 다음 실험에서 수행할 작업을 구분했다. 계측 후 수치는 **General 이모지 주문 폭주 접수** 기준이며, 일반 주문 준비와 큐 소비의 측정값으로 확대하지 않는다. 계측 전 열은 모두 미측정이어서 별도로 두지 않았다.

| 계측 항목 | 필요한 이유 | 최적화 방법 | 해결 과정 | 계측 후 결과 |
| --- | --- | --- | --- | --- |
| 접수 핸들러의 Mapper 생성·모듈 등록 시간 | 최초 Mapper 생성이 초기화 비용에서 차지하는 비중을 확인한다. | 기존 재사용을 유지한다. 현재 값을 기준선으로 잡고, 모듈 등록 중 불필요한 작업이 확인되면 한 가지씩 제거해 JSON 직렬화·역직렬화를 검증한다. | `order_jackson_mapper_init`에 `component`와 `durationMicros`를 기록했다. 생성·모듈 등록 구간을 현재 구성의 초기화 4건에서 측정했다. | 중앙값 **479.6235 ms**, 범위 **458.758~501.976 ms**, 표본 4건. |
| General Wiring의 Mapper 생성·모듈 등록 시간 | 두 번째 Mapper 생성이 실제 병목인지 확인한다. | 핸들러와 Wiring의 비용을 분리한다. 비용이 작은 구간의 제거보다 큰 구간의 계측·개선을 우선한다. | 같은 초기화 4건의 Wiring Mapper 로그를 핸들러 로그와 연결했다. 로그 코드는 General·Cost Optimizer Wiring에 있고, Best Practice는 Cost Optimizer Wiring을 재사용한다. | 중앙값 **0.1815 ms**, 범위 **0.151~0.210 ms**, 표본 4건. 이 계측 순서에서 두 번째 Mapper의 직접 생성 비용은 작았다. |
| 전체 초기화 시간 | Mapper 비용의 분모와 전체 시작 비용의 기준선이 필요하다. | 함수명·게시 버전·산출물을 기록하고 메모리·런타임·아키텍처·SnapStart·부하를 고정한다. 변경 후 같은 로그 지표를 다시 비교한다. | 버전 게시 시 `INIT_REPORT`의 초기화 시간을 Mapper 로그와 연결했다. | 중앙값 **2,304.45 ms**, 범위 **2,145.52~2,434.57 ms**, 표본 4건. 두 Mapper 생성 구간의 합은 각 초기화의 **20.5~21.4%**였다. |
| Validator 생성·최초 Wiring 조립 시간 | Mapper 외에 어느 구간이 비싼지 확인해야 한다. | 생성·조립 시작과 종료를 각각 계측한다. 필요하면 DynamoDB·SQS 클라이언트 획득과 어댑터 조립을 나누고, 경로에 불필요한 구성만 제거한다. 제거 후 입력 검증·SQS 소비를 확인한다. | Validator 시작 메시지는 확인했다. 구간별 소요 시간과 조립 클래스 수는 아직 확보하지 않았다. | **미측정**. 다음 계측 대상이며, 완료된 최적화 효과로 기록하지 않는다. |
| 복원 시간 | 초기화 변경이 실제 호출의 복원 지연에도 영향을 줬는지 확인한다. | 같은 함수·조건에서 복원이 발생한 호출만 분리하고, 변경 전후 표본 수와 P50/P95를 비교한다. 복원 시간은 호출당 한 번만 집계한다. | General fat JAR 접수 버전 `1`의 복원 호출 4건을 현재 기준선으로 기록했다. | 중앙값 **299.63 ms**, 범위 **168.48~668.06 ms**, P95 **668.06 ms**. 재사용·Wiring 변경만의 전후 개선율은 미측정. |
| 요청 실행 시간 | 초기화 작업을 첫 호출로 옮기면 요청 실행이 느려질 수 있다. | 같은 요청 ID의 복원·요청 실행을 연결하고 첫 요청과 웜 요청을 구분한다. 후보 변경 후 첫 요청, 웜 요청, HTTP 응답 시간을 함께 재측정한다. | 위 복원 호출 4건의 `REPORT`를 대조했다. P50은 중앙값, P95는 순위 올림 방식이다. | 중앙값 **1,485.22 ms**, 범위 **1,377.25~3,069.89 ms**, P95 **3,069.89 ms**. 웜 요청 및 재사용 변경 전후 비교는 미측정. |

#### 결과

이번 항목의 성과는 **현재 초기화 비용의 기준선을 확보한 것**이다. `(핸들러 Mapper 생성 시간 + Wiring Mapper 생성 시간) ÷ 전체 초기화 시간 × 100`이 20.5~21.4%였다는 뜻이며, 재사용으로 그만큼 빨라졌다는 뜻이 아니다. 이전 구현과 비교하려면 이전 코드에도 동일 계측을 추가해 같은 조건으로 새 표본을 수집해야 한다.

원시 표본과 CloudWatch 조회 쿼리는 [계측 근거와 재확인 방법](order-lambda-cloudwatch-measurement-guide.md)에 분리했다. 본문 결과를 재현하거나 다음 측정을 진행할 때 사용하며, 결과를 이해하기 위한 필수 읽기 항목은 아니다.

### 4. 복잡한 시작 작업 분리

#### 문제점

폭주 상태 조회와 접수가 공용 서비스를 조립하면서 각 경로에 필요하지 않은 소비 단계의 Catalog 조회·주문·Outbox 저장 의존성까지 초기화했다.

#### 해결 방안

상태 조회는 조회 서비스, 접수는 접수 서비스만 조립한다. 소비 단계에 필요한 구성은 소비 경로에 남긴다.

#### 해결 과정

이모지 주문 폭주 API의 초기화에서 공용 ApplicationService 조립을 상태 조회와 주문 접수로 분리했다. General과 Cost Optimizer에 적용했다. Best Practice는 Cost Optimizer의 접수·조회 핸들러를 사용한다.

| 경로 |수정 전 | 수정 후 | 로컬 초기화 확인 |
| --- | --- | --- | --- |
| 상태 조회 GET | 핸들러 생성자가 공용 서비스를 조립하면서 접수 테이블, SQS, 재시도, Catalog 조회, 주문·Outbox 저장 구성을 초기화했다. | 생성자에 `statusQuery()`의 조회 서비스를 주입한다. DynamoDB 클라이언트와 `OrderQueueReceiptDdbAdapterV1`로 접수 내역을 읽고 `orderedSub`로 소유자를 확인한다. | AWS 리전과 접수 테이블을 설정한 JVM에서 General과 Cost Optimizer 핸들러 생성 성공. |
| 주문 접수 POST | 핸들러는 `enqueue()`를 호출하며 공용 서비스가 소비 단계의 Catalog 조회와 주문·Outbox 저장 구성까지 초기화했다. | 생성자에 `enqueueService()`의 접수 서비스를 주입한다. 서비스에서 요청 검증과 발행 본문 일치 확인을 처리하고, Wiring은 메시지 변환, 접수 테이블, SQS 발행, 재시도만 조립한다. | 접수·재시도 테이블과 SQS URL을 설정하고 주문·Outbox·Catalog 테이블 설정을 뺀 JVM에서 두 핸들러 생성 성공. |

큐 소비는 주문 준비 단계에서 Catalog 조회와 주문·Outbox 저장 구성을 계속 사용한다. 상태 조회와 큐 서비스는 접수 어댑터의 소유자 확인 로직을 공유한다. 주문 접수는 기존 큐 서비스를 사용해 멱등성 및 발행 재시도 동작을 유지한다. [General Wiring](../wiring/order-burst-prepare-wiring/src/main/java/com/memecommerce/order/wiring/burst/prepare/BurstPrepareEmojiItemOrderWiring.java) · [Cost Optimizer Wiring](../wiring/order-burst-prepare-wiring/src/main/java/com/memecommerce/order/wiring/burst/prepare/CostOptimizedBurstPrepareEmojiItemOrderWiring.java) · [접수 서비스](../app/order-burst-prepare-app/src/main/java/com/memecommerce/order/app/burst/prepare/EnqueueEmojiItemOrderService.java) 

#### 결과

상태 조회와 접수의 기본 생성자가 각 경로에 필요한 설정만으로 초기화되는 것을 새 Shadow JAR에서 확인했다. 이 변경으로 두 Lambda가 시작할 때 조립하는 의존성이 줄었다. AWS에 새 버전을 게시한 뒤 함수별로 동일 메모리·런타임·SnapStart 조건에서 `Init Duration`을 비교해야 지연 개선 폭을 판단할 수 있다. 첫 요청의 체감 지연은 같은 조건의 `Restore Duration`과 요청 실행 시간 (`Duration`)으로 비교한다.

### 5. 데이터 연결 재사용

#### 문제점

요청마다 데이터 클라이언트를 다시 생성하면 생성·연결 비용이 반복될 수 있다. 현재 Order가 이미 재사용하는지 먼저 확인했다.

#### 해결 방안

기존 Wiring과 공통 플랫폼의 실행 환경 내 클라이언트 재사용을 유지한다. 이미 적용된 동작을 이번 작업의 신규 개선으로 계산하지 않는다.

#### 해결 과정

| 확인 대상 | General | Cost Optimizer / Best Practice |
| --- | --- | --- |
| DynamoDB SDK·HTTP 클라이언트 | 실행 환경 내 캐시 재사용 | 실행 환경 내 캐시 재사용. Best Practice는 Cost Optimizer 구성 사용 |
| SQS 클라이언트 | 실행 환경 내 재사용 | 실행 환경 내 재사용 |

#### 결과

재사용 로직은 기존부터 있어 코드 변경 없이 유지했다. 재사용 전후 생성 횟수·연결 시간·요청 실행 시간은 **미측정**이며 개선율을 계산하지 않는다.

### 6. Provisioned Concurrency·SnapStart

#### 문제점

시작 지연을 줄이는 방식으로 SnapStart와 Provisioned Concurrency를 비교할 수 있지만, Order에는 두 방식을 같은 조건에서 비교한 기록이 없다.

#### 해결 방안

기존 게시 버전과 `live` 별칭의 SnapStart를 유지한다. Provisioned Concurrency는 이번 Order 비교에 추가하지 않는다. 두 방식을 비교할 때는 별도 구성에서 지연과 비용을 함께 측정한다.

#### 해결 과정

General 주문 준비 v26·v27 모두 SnapStart 사용 상태에서 패키징을 비교했다. 이 비교는 SnapStart 사용 여부나 Provisioned Concurrency와의 비교가 아니다. User 모듈의 별도 측정 기록은 Order 결과에 합산하지 않는다.

#### 결과

| 독립 비교 항목 | SnapStart 적용 전후 비교 | Provisioned Concurrency 비교 |
| --- | --- | --- |
| 시작 지연 | 미측정 | 미측정 |
| HTTP 응답 시간 P95 | 미측정 | 미측정 |
| 실제 비용 | 미측정 | 미측정 |

기존 SnapStart 유지 외의 신규 변경은 없다. 패키징 전후의 복원 시간은 [8번 ZIP 구조](#8-java-lib-zip-구조)의 결과로 해석한다.

### 7. 공통 의존성의 복잡성 관리

#### 문제점

Lambda 어댑터에서 Wiring과 Infra를 거쳐 `:platform:aws:ddb`, `:platform:aws:sqs` 같은 공통 모듈의 SDK가 전이됐다. DynamoDB, SQS, SNS 같은 개별 서비스 SDK도 SDK Core, 인증, HTTP 전송 모듈을 공유한다. 한 함수의 실제 클래스패스를 파악하려면 어댑터의 직접 선언, 내부 모듈의 전이 의존성, 루트와 개별 모듈의 BOM을 함께 확인해야 했다.

변경 전 소스에는 AWS SDK 버전 **5개**가 선언돼 있었다. 루트는 `2.25.53`, User의 Cognito Infra는 `2.25.60`, Payment 일부는 `2.28.29`, Order Infra와 다수 모듈은 `2.35.0`, Cognito 플랫폼은 `2.42.4`를 선언했다. 이 수치는 소스의 버전 선언 수다. 변경 전 모든 모듈의 최종 해석 버전은 기록되지 않았다. 변경 후에는 백엔드 `runtimeClasspath` **671개**를 점검했으며, SDK를 사용하는 **265개**에서 모두 `2.42.4`로 해석됐다.

#### 해결 방안

루트 BOM과 공통 제외 규칙으로 SDK 버전·HTTP 전송 구성을 관리한다. 함수 간 SDK 중복은 ZIP과 공유 Layer로 분리해 업로드 총량과 배포·복원 관리 비용을 함께 비교한다.

#### 해결 과정

`:order`의 각 `build.gradle`에 흩어진 BOM과 소비 어댑터의 SNS 직접 버전 선언을 제거했다. 어느 주문 모듈에서 SDK를 사용하더라도 루트 BOM을 따르며, Apache·Netty HTTP 클라이언트와 DynamoDB Enhanced는 공통 Gradle 규칙으로 제외된다. Order가 기존에 사용하던 URLConnection 전송 구성은 이 규칙과 호환된다. [루트 Gradle 설정](../../build.gradle#L51) · [주문 큐 소비 Gradle](../adapters/lambda-consumer-event/build.gradle)

`dynamodb-enhanced` 제외는 백엔드 Gradle 서브프로젝트 전체에 적용된다. 현재 소스에서 `DynamoDbEnhancedClient` 사용처를 찾지 못했고, 런타임 의존성 점검에서도 Enhanced 모듈은 검출되지 않았다. 저수준 AWS SDK v2의 `DynamoDbClient`는 계속 사용한다. Enhanced 제외로 절감한 개별 함수의 바이트는 변경 전 패키지에 해당 모듈이 들어 있었는지에 따라 달라진다.

| 비교 항목 | 개선 전 | 개선 후 |
| --- | --- | --- |
| AWS SDK 버전 기준 | 루트 BOM과 모듈별 BOM·직접 버전이 병존했다. | 백엔드 전체는 루트 BOM `2.42.4`를 사용한다. |
| HTTP 클라이언트 제외 | Order 어댑터·Wiring·Infra의 여러 Gradle 파일에 Apache·Netty 제외가 반복됐다. | 루트에서 Apache·Netty를 일괄 제외한다. DynamoDB Enhanced도 같은 위치에서 제외한다. |
| 의존성 확인 범위 | 버전이나 제외 규칙을 변경할 때 모듈별 선언과 전이 의존성을 함께 점검해야 했다. | 루트 설정에서 공통 정책을 변경하고 각 모듈의 `runtimeClasspath`에서 해석 결과를 검증한다. |
| 함수 간 배포 중복 | 함수마다 SDK를 포함한 fat JAR을 업로드했다. | Gradle 규칙 통일만으로 SDK 중복은 없어지지 않았다. General 배포에서는 별도의 ZIP + Layer 구성으로 SDK를 공유한다. |

##### ZIP·Layer 검토 당시의 판단과 현재 상태

아래는 최초 로컬 비교를 설계할 때의 판단이다. 당시 우선 작업은 **Gradle 규칙 통일**이었다. 이후 General에는 ZIP + Layer를 배포했고, Best Practice는 ZIP + Layer 배포 코드와 로컬 빌드까지 확인했다. Best Practice의 AWS 배포 완료를 뜻하지 않는다. 현재 fat JAR로 배포할 수 있다. 함수 `lib/` ZIP은 개별 JAR과 서비스 로더를 확인하기 쉬워 패키징 비교에 사용한다. Layer는 폭주 접수와 큐 소비만 1차 검증 대상으로 잡는다. 기존 로컬 두 JAR에서 AWS SDK 클래스 **6,537개**의 경로·CRC·비압축 크기가 일치했다. DynamoDB·SQS와 SDK 공통 런타임을 공유하고, 소비에서만 쓰는 SNS는 소비 패키지에 둔다. Order 도메인 코드와 Wiring은 함수 패키지에 둔다. Layer 적용 판단에는 그룹 업로드 총량, 함수별 비압축 크기, 시작 지연, 별도 Layer 버전의 배포·롤백 관리 비용을 함께 반영한다.

##### `:order` 외 Layer·ZIP 검증 후보

아래는 기존 로컬 Shadow JAR에서 공통 SDK 클래스가 확인됐고, 독립 배포되는 함수 사이에 공유할 서비스 SDK를 구분할 수 있는 후보만 골랐다. 클래스 개수는 후보 선별 기준이며 실제 Layer 절감 바이트는 산출물을 새로 빌드해 계산한다.

| 모듈과 Lambda 어댑터 | 공통 SDK 클래스 | 검증 범위 |
| --- | ---: | --- |
| `:promotion` 등록·스케줄 | 8,934 | DynamoDB·SQS·S3와 공통 런타임 |
| `:payment` 기본·폭주 확인 | 6,953 | DynamoDB·SQS·Scheduler와 공통 런타임 |
| `:file` 기본·이벤트 | 6,477 | DynamoDB·S3와 공통 런타임 |
| `:inventory` 소비·스트림 | 4,690 | DynamoDB·SQS와 공통 런타임 |
| `:commerce-catalog` 소비·스트림 | 4,690 | DynamoDB·SQS와 공통 런타임 |

#### 결과

**로컬 fat JAR → ZIP → ZIP + Layer 비교**
동일 커밋과 SDK 버전에서 fat JAR을 기준으로 두고, SDK 포함 `lib/` 함수 ZIP을 새로 빌드해 **ZIP 형식의 효과**를 확인한다. 그 ZIP에서 공통 SDK를 빼고 `java/lib/` Layer ZIP을 붙인 구성과 비교하면 **Layer 분리의 효과**를 확인할 수 있다. [AWS Java 함수 ZIP](https://docs.aws.amazon.com/lambda/latest/dg/java-package.html) · [AWS Java Lambda Layer](https://docs.aws.amazon.com/lambda/latest/dg/java-layers.html)

| 비교 항목 | A. SDK 포함 fat JAR | B. SDK 포함 함수 ZIP | C. 함수 ZIP + 공유 Layer |
| --- | --- | --- | --- |
| 폭주 접수 함수 업로드 | 17.54 MiB | 15.71 MiB | 5.67 MiB |
| 큐 소비 함수 업로드 | 18.18 MiB | 16.25 MiB | 6.21 MiB |
| 두 함수가 공유하는 Layer 업로드 | 해당 없음 | 해당 없음 | 10.04 MiB |
| 두 함수 동시 배포 업로드 합계 | **35.72 MiB** | **31.97 MiB** | **21.92 MiB** |
| 폭주 접수 비압축 크기 | 49.21 MiB | 17.85 MiB | 17.85 MiB |
| 큐 소비 비압축 크기 | 51.84 MiB | 18.49 MiB | 18.49 MiB |
| 함수와 Layer 간 중복 클래스 | 해당 없음 | 해당 없음 | 두 함수 각각 0개 |
| 초기화 시간 (`Init Duration`)·복원 시간 (`Restore Duration`) | 이 로컬 실험에서는 미측정 | [General 주문 폭주 실측](#general-주문-폭주-실측) | 미배포 |

AWS SDK `2.42.4`의 동일 작업 트리에서 로컬로 빌드해 측정했다. C의 Layer에는 두 어댑터의 `runtimeClasspath`에서 공통으로 해석된 AWS SDK JAR 29개를 넣었다. 그룹 업로드 합계는 Layer ZIP을 한 번 계산했다. 비압축 크기는 외부 아카이브의 엔트리 크기 합계다. B와 C의 개별 라이브러리 JAR은 그 자체의 파일 크기로 합산했고, C는 각 함수에 연결된 Layer 크기를 더했다. 중복 클래스는 Java 모듈 기술자인 `module-info.class`를 제외한 함수·Layer 교집합이다.

**결론.** SDK 버전과 제외 규칙이 여러 Gradle 파일에 흩어져 변경 시 각 모듈의 설정을 추적해야 했다. 루트 BOM과 공통 제외 규칙으로 통일한 뒤 SDK를 쓰는 265개 런타임 클래스패스의 버전 해석이 일치하는 것을 확인했다. 로컬에서는 두 주문 함수의 업로드 합계가 fat JAR 대비 함수 ZIP에서 **10.5%** 줄었고, ZIP에서 공통 Layer를 분리하니 합계가 **10.04 MiB(31.4%)** 더 줄었다. Order에서는 ZIP을 먼저 적용해 검증하고, 공통 Layer는 폭주 접수·소비 두 함수의 배포 후보로 둔다. Lambda에서 접수·상태 조회·소비·DLQ 알림, 서비스 로더, 시작 지연을 검증한 뒤 적용을 결정한다.

### 8. Java `lib/` ZIP 구조

#### 문제점

fat JAR 안에 합쳐진 함수 코드와 라이브러리를 분리해 확인하기 어렵고, 함수마다 같은 SDK를 업로드했다. 파일 구조를 바꾼 뒤 실제 주문 흐름과 지연이 유지되는지도 확인해야 했다.

#### 해결 방안

함수는 `lib/` ZIP, 공유 SDK는 `java/lib/` Layer로 구성한다. ZIP 형식만의 효과와 SDK 공유의 효과를 구분하며, 동작 검증과 요청 지표를 함께 기록한다.

#### 해결 과정

General 폭주 접수의 fat JAR과 SDK 포함 ZIP 표본, 일반 주문 준비의 fat JAR v26과 ZIP + Layer v27 표본을 각각 별도 비교로 기록했다. 로그의 요청 ID와 실행 보고서를 대조해 복원 시간·요청 실행 시간·HTTP 응답 시간·주문 확인 시간을 연결했다. 비교 조건을 고정하는 것이 목표이지만, 기존 AWS 표본만으로 동일 소스나 개별 변경 효과가 완전히 통제됐다고 단정하지 않는다.

#### 결과

##### General 주문 폭주 실측

General Order dev 스택에서 이모지 주문 폭주 접수, 상태 조회, 큐 소비를 fat JAR과 함수 ZIP으로 비교한다. 통제 실험에서는 소스·AWS SDK BOM·Java 런타임·아키텍처·메모리·SnapStart·FIFO 소비 설정을 고정한다. 아래 기존 표본에서 확인된 조건은 각 표에만 기록했다. API 주소와 부하 조건을 고정하고, 각 실행에 아직 해당 아이템을 주문하지 않은 테스트 구매자를 배정한다. 초기화와 복원은 CloudWatch에서 확인한 표본만 집계하고, API 지표는 동일 부하별로 비교한다.

이 절에는 General 폭주 핸들러의 fat JAR 기준선과 재배포 후 ZIP 표본을 기록한다. 현재 General 기본 배포에는 폭주 핸들러를 포함하지 않으며, 기본 테스트는 `PrepareOrderLineHandler`의 `POST /prepare`를 사용한다. 폭주 패키지를 비교하려면 `deploy-order.ps1 -Burst`로 배포한 환경에 `--order-path burst`를 명시한다. 통제 비교의 fat JAR 기준선은 비교 대상 ZIP과 같은 작업 트리의 `shadowJar` 산출물을 사용한다. [Order 배포 스크립트](../../scripts/deploy-order.ps1)

폭주 구성의 검증 순서는 **1차 `lib/` 함수 ZIP**, **2차 `lib/` 함수 ZIP + 공유 SDK Layer**다. 1차 `-Burst` 배포에서는 폭주 접수·상태 조회·발행 복구와 폭주 큐 소비에 두 ZIP을 사용한다. 2차는 같은 폭주 템플릿과 설정에서 공유 Layer 분리의 영향을 비교한다.

| 1차 배포용 로컬 Gradle 산출물 | 파일 크기 (바이트) | 비압축 크기 (바이트) |
| --- | ---: | ---: |
| 접수·조회·발행 복구 `lambda-burst-prepare.zip` | 16,477,021 | 18,719,000 |
| 폭주 큐 소비 `lambda-order-burst-consumer-event.zip` | 17,046,841 | 19,393,558 |
| **합계** | **33,523,862** | **38,112,558** |

배포 스크립트는 업로드 후 S3 `ContentLength`와 로컬 바이트가 일치하는지 확인한다. 아래 업로드 크기는 `build/order-deployments/20261116130029463/artifact-sizes.json`에서 확인했고, 두 ZIP의 S3 키는 재배포된 Order 스택의 파라미터와 일치했다.

| 패키지 및 환경 | fat JAR | `lib/` 함수 ZIP |
| --- | --- | --- |
| 소스 리비전 및 SDK BOM | 미측정 | 미측정 |
| 접수·조회·소비 Lambda 게시 버전 및 별칭 | 접수 버전 `1` · `live` | 재생성된 접수 함수 버전 `1` · `live` |
| Java 런타임·아키텍처·메모리·SnapStart | 접수 Java 17 `AmazonLinux2.v139` · arm64 · 1,536 MB · SnapStart 사용 | 접수 Java 17 `AmazonLinux2.v139` · arm64 · 1,536 MB · SnapStart 사용 · Layer 없음 |
| 접수·조회 공용 패키지 S3 키 / 업로드 바이트 | 미측정 | `snapshots/lambda/lambda-burst-prepare/manual/da9d41a96/20261116130029463/lambda-burst-prepare.zip` · 16,477,021 |
| 접수·조회 공용 패키지 비압축 바이트 | 미측정 | 18,719,000 |
| 폭주 소비 패키지 S3 키 / 업로드 바이트 | 미측정 | `snapshots/lambda/lambda-order-consumer-event/manual/da9d41a96/20261116130029463/lambda-order-burst-consumer-event.zip` · 17,046,841 |
| 폭주 소비 패키지 비압축 바이트 | 미측정 | 19,393,558 |
| 접수·조회 및 폭주 소비 업로드 합계 (바이트) | 미측정 | 33,523,862 |

비압축 크기는 외부 아카이브 엔트리의 비압축 크기 합계를 사용한다.

| Lambda 지표 | fat JAR | `lib/` 함수 ZIP |
| --- | --- | --- |
| 접수 초기화 시간 (`Init Duration`) 표본 수·P50·P95 (ms) | 미측정 | 2건 · 2,041.54 · 2,172.62 |
| 상태 조회 초기화 시간 (`Init Duration`) 표본 수·P50·P95 (ms) | 미측정 | 미측정 |
| 큐 소비 초기화 시간 (`Init Duration`) 표본 수·P50·P95 (ms) | 미측정 | 미측정 |
| 접수 복원 시간 (`Restore Duration`) 표본 수·P50·P95 (ms) | 4건 · 299.63 · 668.06 | 1건 · 714.35 · 714.35 |
| 상태 조회 복원 시간 (`Restore Duration`) 표본 수·P50·P95 (ms) | 미측정 | 미측정 |
| 큐 소비 복원 시간 (`Restore Duration`) 표본 수·P50·P95 (ms) | 미측정 | 미측정 |
| 첫 요청 실행 시간 (`Duration`) P50·P95 (ms, 함수별) | 접수 4건 · 1,485.22 · 3,069.89 | 접수 1건 · 1,698.68 · 1,698.68 |
| 웜 요청 실행 시간 (`Duration`) P50·P95 (ms, 함수별) | 미측정 | 미측정 |

SnapStart 함수의 초기화는 버전 게시 시 `INIT_REPORT`, 복원은 `RESTORE_REPORT` 또는 해당 호출의 `REPORT`에서 확인한다. 복원 시간은 호출당 한 번만 집계한다. Lambda 지표의 P50은 중앙값, P95는 순위 올림 방식이다. SnapStart 설정에 따라 얻을 수 없는 필드는 결과를 정리할 때 해당 없음으로 표시한다.

| General API·큐 지표 (부하별) | fat JAR | `lib/` 함수 ZIP |
| --- | --- | --- |
| 보고서 경로 | 아래 표본 2~4의 실행 보고서 | `general-20261116T131312Z-a179f4b9-v2/general-1-sample-01-v2.json` |
| 목표 RPS·실제 발송 건수·표본 수 | 회차당 1 RPS · 1건, 총 3회 | 1 RPS · 1건 · 1회 |
| 접수 POST HTTP 응답 시간 P50·P95·P99 (ms) | 4,282 · 5,547 · 5,547 | 3,984 · 3,984 · 3,984 |
| 접수 성공률 (유효한 HTTP 202) | 3/3 (100%) | 1/1 (100%) |
| 상태 조회 GET HTTP 응답 시간 P50·P95 (ms) | 미측정 | 미측정 |
| 접수 → 큐 처리 성공 P50·P95 (ms) | 1,828 · 1,922 | 2,547 · 2,547 |
| 접수 → 실제 주문 확인 P50·P95 (ms) | 3,890 · 3,968 | 6,141 · 6,141 |
| 300초 이내 주문 확인 건수·비율 | 3/3 (100%) | 1/1 (100%) |
| Lambda 오류·SQS DLQ 건수 | 미측정 | 미측정 |

접수·큐 처리·주문 확인 지표는 General 비교 실행기의 표본별 JSON에서 가져온다. 상태 조회 GET 응답 지연은 API Gateway 액세스 로그에서 해당 라우트만 집계한다.

General fat JAR의 복원·요청 실행 시간은 [3번 복원 및 요청 실행 시간](#복원-및-요청-처리-시간)의 표본 1~4를 사용했다. API·주문 완료 지표는 같은 아이템을 사용한 표본 2~4의 실행 보고서를 사용했다. API P50은 중앙값, P95·P99는 순위 올림 방식이다.

##### General 표본 1~3의 API 결과

각 회차에서 1 RPS로 이모지 아이템 `31b48cbf-6499-46b1-b0b4-b6129ea98b66`을 단가 10원에 1건 요청했다.

| 표본 | 실행 보고서 | POST HTTP 응답 시간 | 접수 → 큐 성공 | 접수 → 주문 확인 | 발송 → 주문 확인 | 300초 내 주문 확인 |
|----| --- | --- | ---: | ---: | ---: | ---: |
| 1  | `general-20261116T120805Z-35177412-v2/general-1-sample-01-v2.json` | HTTP 202 · 4,282 ms | 1,922 ms | 3,968 ms | 8,250 ms | 1/1 (100%) |
| 2  | `general-20261116T122407Z-47921894-v2/general-1-sample-01-v2.json` | HTTP 202 · 3,468 ms | 1,704 ms | 3,610 ms | 7,078 ms | 1/1 (100%) |
| 3  | `general-20261116T123857Z-990e4e3f-v2/general-1-sample-01-v2.json` | HTTP 202 · 5,547 ms | 1,828 ms | 3,890 ms | 9,437 ms | 1/1 (100%) |

세 실행 보고서 모두 큐 상태 `SUCCEEDED`와 주문 상세 HTTP 200을 확인했다. 주문 접수 ID를 CloudWatch 로그와 대조해 fat JAR 기준선의 표본 2~4와 연결했다.

##### General 일반 주문 준비 패키징 표본

**fat JAR 기준선**

재배포된 General V2의 `POST /prepare`를 사용했다. 
사용자 제공 CloudWatch `REPORT`와 1 RPS 실행 보고서를 호출 경로와 시간대로 대조했다. 
이 요청을 처리한 `PrepareOrderLineHandler`의 게시 버전은 `26`이며, 
배포 산출물은 `lambda-order-prepare.jar`다.

| Lambda 요청 ID | 초기화 시간 (`Init Duration`, ms) | 복원 시간 (`Restore Duration`, ms) | 요청 실행 시간 (`Duration`, ms) | 과금 복원 시간 (`Billed Restore Duration`, ms) | 과금 시간 (`Billed Duration`, ms) | 메모리 설정 / 최대 사용량 | 주문 준비 HTTP 응답 시간 | 응답 → 주문 확인 | 요청 시작 → 주문 확인 | 300초 내 주문 확인 |
| --- |---------------------:| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `2a1bd07b-c418-4add-a27f-63a74ab7e867` |                  미측정 | 613.88 | 3,439.87 | 166 | 3,606 | 1,536 / 178 MB | HTTP 200 · 5,657 ms | 2,140 ms | 7,797 ms | 1/1 (100%) |
| `a40eafcd-643b-4469-bf80-71632912333e` |                  미측정 | 415.37 | 1,661.21 | 84 | 1,746 | 1,536 / 178 MB | HTTP 200 · 3,875 ms | 1,953 ms | 5,828 ms | 1/1 (100%) |
| `072e8833-7622-4d12-b5c3-f4d6f65f363b` |             1,884.77 | 362.16 | 1,676.93 | 122 | 1,799 | 1,536 / 178 MB | HTTP 200 · 4,922 ms | 1,891 ms | 6,813 ms | 1/1 (100%) |
| `07d3fd56-b036-4681-91be-e4af40b57234` |             1,867.25 | 454.54 | 1,721.34 | 142 | 1,864 | 1,536 / 178 MB | HTTP 200 · 3,766 ms | 1,812 ms | 5,578 ms | 1/1 (100%) |

버전 `26`의 `Init Duration`은 사용자 제공 CloudWatch `INIT_REPORT` 2건을 기록했다. 초기화 비교에는 실측값이 있는 두 표본을 사용한다.

**함수 ZIP + 공유 AWS SDK Layer 표본**

각 표본은 재배포된 General V2의 `POST /prepare`를 1 RPS로 1회 호출해 수집했다. `PrepareOrderLineHandler`의 `live` 별칭은 게시 버전 `27`을 가리킨다. Java 17 · x86_64 · 1,536 MB이며 SnapStart가 활성화되어 있다. S3 업로드 확인값은 주문 준비 함수 ZIP **5,742,139 bytes**, 공유 SDK Layer ZIP **12,012,701 bytes**다. 함수는 `memeowhub-order-aws-sdk-dev:1`을 사용한다.

| Lambda 요청 ID | 초기화 시간 (`Init Duration`, ms) | 복원 시간 (`Restore Duration`, ms) | 요청 실행 시간 (`Duration`, ms) | 과금 복원 시간 (`Billed Restore Duration`, ms) | 과금 시간 (`Billed Duration`, ms) | 메모리 설정 / 최대 사용량 | 주문 준비 HTTP 응답 시간 | 응답 → 주문 확인 | 요청 시작 → 주문 확인 | 300초 내 주문 확인 |
| --- |---------------------:| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `21cf26b9-87f0-464a-91f2-c0298127db8c` |             1,683.37 | 632.45 | 2,302.06 | 164 | 2,467 | 1,536 / 174 MB | HTTP 200 · 4,797 ms | 3,203 ms | 8,000 ms | 1/1 (100%) |
| `428ad357-272e-4ad5-952d-16ea3f7f1cba` |             1,682.56 | 355.35 | 1,306.35 | 61 | 1,368 | 1,536 / 174 MB | HTTP 200 · 3,422 ms | 1,750 ms | 5,172 ms | 1/1 (100%) |
| `0bb51ec4-1262-49db-8113-ba855974307c` |                  미측정 | 338.99 | 1,348.82 | 120 | 1,469 | 1,536 / 174 MB | HTTP 200 · 3,438 ms | 1,594 ms | 5,032 ms | 1/1 (100%) |
| `4604dafc-ff88-4f9f-810d-e096e8ae7042` | 미측정 | 441.61 | 1,304.38 | 128 | 1,433 | 1,536 / 174 MB | HTTP 200 · 3,469 ms | 1,703 ms | 5,172 ms | 1/1 (100%) |

표본 1~4는 실행 보고서의 호출 시각과 CloudWatch 로그의 `START` 시각을 대조해 게시 버전 `27`의 호출과 연결했다. 복원 시간은 `RESTORE_REPORT`와 요청별 `REPORT`에서 일치했고, 실행 시간·과금 시간·최대 메모리 사용량은 같은 요청 ID의 `REPORT`에서 확인했다. 표본 3·4의 `Init Duration`은 미측정이다.

- 세 번째 표본 실행 보고서 `general-prepare-20261116T160106Z-c5196d0c-v2/general-1-sample-01-v2.json`
- 네 번째 표본 실행 보고서 `general-prepare-20261116T161932Z-10843175-v2/general-1-sample-01-v2.json`

## 최종 결과 및 보고

### General 일반 주문 준비 실측 요약

`POST /prepare`를 1 RPS로 1건씩 실행한 fat JAR 버전 `26`과 함수 ZIP + SDK Layer 버전 `27`을 비교했다. 시간 지표는 각 구성의 중앙값이며, 변화율은 fat JAR 기준이다.

| 지표 | fat JAR v26 | 함수 ZIP + SDK Layer v27 | 변화 |
| --- | ---: | ---: | ---: |
| 초기화 시간 (`Init Duration`, 각 2건) | 1,876.01 ms | 1,682.97 ms | 10.3% 감소 |
| 복원 시간 (`Restore Duration`, 각 4건) | 434.96 ms | 398.48 ms | 8.4% 감소 |
| 요청 실행 시간 (`Duration`, 각 4건) | 1,699.14 ms | 1,327.59 ms | 21.9% 감소 |
| 과금 시간 (`Billed Duration`, 각 4건) | 1,831.50 ms | 1,451.00 ms | 20.8% 감소 |
| 주문 준비 HTTP 응답 시간 (각 4건) | 4,398.50 ms | 3,453.50 ms | 21.5% 감소 |
| 요청 시작 → 주문 확인 (각 4건) | 6,320.50 ms | 5,172.00 ms | 18.2% 감소 |
| 최대 메모리 사용량 (각 4건) | 178 MB | 174 MB | 4 MB 감소 |
| HTTP 200 및 300초 내 주문 확인 | 4/4 | 4/4 | 두 구성 모두 100% |

**1~8번 최적화 최종 정리**

아래 표는 각 항목의 적용 결과와 검증 범위를 정리한 것이다. 위 v26·v27 실측은 일반 주문 준비의 패키징 구성 비교이며, 1~8번을 각각 변경한 독립 실험은 아니다. 폭주 주문과 로컬 빌드에서 얻은 수치는 해당 범위를 명시했다.

| 개선점 | 적용 및 검증 결과 | 최종 판단 |
| --- | --- | --- |
| 1. 메모리 조정 | 일반 주문 준비의 패키지 최적화 구성에서 1,536 MB와 2,048 MB를 각 1건 비교했다. 2,048 MB에서 요청 실행 시간이 14.4% 줄었고, 과금 기준 사용량은 약 15.3% 늘었다. | General 기본값은 **1,536 MB 유지**. 위 v26·v27 비교도 1,536 MB로 수행했다. 2,048 MB 상향은 반복 측정 후 판단한다. |
| 2. 배포 패키지 경량화 | Order 배포 대상 Lambda 어댑터 12개에서 Apache·Netty HTTP 클라이언트를 제외하고, 폭주 접수·소비에서 미사용 Product CRUD Wiring을 제거했다. 로컬 폭주 접수 JAR은 26.95 → 17.27 MiB(35.9% 감소), 소비 JAR은 27.76 → 18.13 MiB(34.7% 감소)였다. | **경량화 적용 완료**. 위 일반 주문 준비 v26·v27의 지연 차이를 이 경량화 작업만의 효과로 해석할 수는 없다. |
| 3. 초기화 코드·외부 의존성 최적화 | 공통 Jackson 설정과 Mapper·Validator 재사용을 유지하고 Mapper 초기화 시간을 계측했다. General 폭주 접수 4건에서 Mapper 두 구간의 합은 전체 초기화 시간의 20.5~21.4%, 두 번째 Mapper 생성은 최대 0.21 ms였다. | **재사용 유지·계측 기준선 확보**. 일반 주문 준비 초기화 시간 중앙값은 1,876.01 → 1,682.97 ms(10.3% 감소)였으나, Mapper·Validator 변경만의 효과는 미측정이다. Validator 생성과 Wiring 조립 비용은 추가 계측이 필요하다. |
| 4. 복잡한 시작 작업 분리 | General·Cost Optimizer의 폭주 상태 조회와 주문 접수 Wiring을 분리했다. 경로별 최소 설정으로 배포 JAR의 핸들러가 로컬 JVM에서 초기화되는 것을 확인했다. | **폭주 경로 분리 및 로컬 검증 완료**. 일반 주문 준비와는 별도 경로이며, 분리만의 Lambda 지연 개선 폭은 미측정이다. |
| 5. 데이터 연결 재사용 | 실행 환경 안에서 DynamoDB SDK·HTTP 클라이언트와 SQS 클라이언트를 재사용하는 기존 구성을 확인했다. | **기존 재사용 유지**. 재사용 전후의 별도 실측은 제외했으므로 수치 효과를 산정하지 않는다. |
| 6. Provisioned Concurrency·SnapStart | General 일반 주문 준비 v26·v27 모두 게시 버전의 SnapStart를 사용했다. 복원 시간 중앙값은 434.96 → 398.48 ms(8.4% 감소)였고, ZIP + Layer의 최대 복원 시간은 632.45 ms였다. | **SnapStart 유지**. Provisioned Concurrency 비교 실측은 제외했다. 위 수치는 SnapStart 사용 여부의 효과를 비교한 값이 아니다. |
| 7. 공통 의존성의 복잡성 관리 | 루트 Gradle에서 AWS SDK BOM `2.42.4`와 Apache·Netty·DynamoDB Enhanced 제외 규칙을 통일했다. SDK 사용 런타임 클래스패스 265개의 버전 해석이 일치했다. General 수동 배포에서는 공용 SDK JAR 32개를 Layer로 분리하고 Lambda 20개가 이를 참조한다. | **의존성 규칙 통일·공유 Layer 적용 완료**. 함수 ZIP 11개와 Layer 1개의 S3 확인 업로드 합계는 **66,610,415 bytes**다. 동일 범위의 변경 전 총량은 없어 General 전체 절감률은 산정하지 않는다. |
| 8. Java `lib/` ZIP 구조 | 일반 주문 준비 v27은 함수 ZIP **5,742,139 bytes**와 공유 SDK Layer ZIP **12,012,701 bytes**로 배포했다. 일반 주문 준비의 요청 실행 시간·HTTP 응답 시간·주문 확인 시간의 중앙값은 각각 21.9%·21.5%·18.2% 감소했고, 4/4건이 성공했다. 별도 로컬 폭주 두 함수의 업로드 합계는 fat JAR 35.72 → 함수 ZIP 31.97 → ZIP + Layer 21.92 MiB였다. | **General ZIP + Layer 배포 및 주문 흐름 검증 완료**. 로컬 폭주 두 함수의 단계별 절감률은 10.5%, 31.4%이며, 일반 주문 준비의 패키지 절감률과 구분한다. ZIP 형식과 Layer 분리 각각의 지연 효과는 분리 측정하지 않았다. |

General 수동 배포의 S3 확인값은 **함수 ZIP 11개 54,597,714 bytes + 공유 SDK Layer ZIP 12,012,701 bytes = 총 66,610,415 bytes**다. 공유 Layer는 한 번만 합산했으며, 주문 준비 함수 ZIP 크기는 Layer를 제외한 값이다.

**`:order` 어댑터 전체의 개선 전·후 변경 사항**

배포 대상 어댑터 12개를 기준으로 공통 변경과 경로별 변경을 정리했다. General 수동 배포의 함수 ZIP 11개·Lambda 20개는 산출물·함수 기준의 별도 집계다. `미측정`은 비교 수치나 신규 반영 기록이 없는 경우에 공통으로 사용한다. 기존 구성 유지·미적용 여부는 해당 행의 설명을 따른다. 실험 결과와 향후 적용 계획은 실제 적용 결과와 구분해 기록했다.

| 개선 항목 | 개선 전 | 개선 사항 반영 후                                                                                                     | 적용 범위 및 확인된 변화 | 실제 수치 변화 기록 | 실제 반영 기록 |
| --- | --- |----------------------------------------------------------------------------------------------------------------| --- | --- | --- |
| 1. 메모리 조정 | 일반 주문 준비의 메모리 설정은 1,536 MB였다. | 비교 실험에서 메모리를 1,536 MB에서 2,048 MB로 상향했다. 실제 배포 설정 및 적용 계획은 실제 반영 기록에 구분했다.                                      | 2,048 MB 단일 표본은 실행 시간 14.4% 감소·과금 기준 사용량 약 15.3% 증가였다. | `POST /v2/orders/prepare` · 동일 경량화 v2 패키지에서 메모리 **1,536 → 2,048 MB**(게시 버전 21 → 22): 요청 실행 시간 (`Duration`) **3,599.51 → 3,082.90 ms**, **516.61 ms(14.4%) 단축**. `Restore Duration` **654.71 → 620.06 ms**, 34.65 ms(5.3%) 단축. 과금 시간 3,769 → 3,258 ms, 과금 기준 사용량 약 5.65 → 6.52 GB·초(15.3% 증가). 구성별 1건이며 HTTP 응답 전후 수치는 미측정이다. | 현재 **dev 환경은 1,536 MB로 적용**되어 있다. `:order` 모듈은 **2,048 MB로 상향 조정 예정**이며, **조회/수정/삭제 서브 모듈은 1,536 MB 유지 예정**이다. 2,048 MB 비교 실측과 실제 dev 배포 설정은 구분한다. |
| 2. 배포 패키지 경량화 | 패키지에 Apache·Netty HTTP 클라이언트가 포함됐고, 폭주 접수·소비에는 미사용 Product CRUD Wiring의 전이 의존성이 포함됐다. | 배포 대상 12개 어댑터에서 Apache·Netty를 제외하고, 폭주 접수·소비에서는 미사용 Wiring도 제거했다.                                              | **12개 어댑터 공통 경량화 + 폭주 경로 추가 정리**. 로컬 폭주 접수 JAR은 35.9%, 소비 JAR은 34.7% 작아졌다. 나머지 어댑터의 개별 절감률은 미측정이다. | **v0(미적용) → v1(Apache·Netty 제외) → v2(미사용 Wiring 추가 제거)**. 폭주 접수 `.class` **16,405 → 12,843 → 10,387개**: 단계별 −3,562개(21.7%), −2,456개(19.1%), 총 **−6,018개(36.7%)**. 큐 소비 **16,827 → 13,265 → 10,854개**: 단계별 −3,562개(21.2%), −2,411개(18.2%), 총 **−5,973개(35.5%)**. 접수·소비 합계 **33,232 → 26,108 → 21,241개**, 총 **−11,991개(36.1%)**. 업로드는 접수 **26.95 → 21.48 → 17.27 MiB**(총 −9.68 MiB, 35.9%), 소비 **27.76 → 22.28 → 18.13 MiB**(총 −9.63 MiB, 34.7%). 소비 S3 SDK 클래스 **2,274 → 2,274 → 0개**. 로컬 JAR 엔트리 실측이며 전체 12개 어댑터의 합계는 아니다. | **코드 반영 완료**. Order 배포 대상 Lambda 어댑터 12개에 Apache·Netty 제외 규칙을 적용했다. 폭주 접수·큐 소비의 미사용 Product CRUD Wiring 제거도 반영했다. 개별 산출물의 전후 크기·클래스 수는 폭주 두 어댑터의 로컬 빌드에서 확인했다. |
| 3. 초기화 코드·외부 의존성 최적화 | 공통 Jackson 설정과 Mapper·Validator 재사용은 기존부터 적용돼 있었다. 계측 로그 추가 전에는 Mapper 생성 비용을 기록하지 않아 재사용 적용 전후의 개선 폭을 비교할 수 없었다. | 폭주 접수 핸들러와 General·Cost Optimizer Wiring에 Mapper 생성·모듈 등록 시간 로그를 추가했다.                                         | **초기화 계측 추가**. General 폭주 접수 4건의 초기화 기준선을 확보했다. | 계측 전 **미측정 → 계측 후 초기화 4건 확보**. General 폭주 접수 핸들러 Mapper 중앙값 **479,623.5 µs(479.62 ms)**, Wiring Mapper **181.5 µs(0.18 ms)**, 전체 초기화 시간 **2,304.45 ms**. 계측 후 현재 구성에서 **(핸들러 Mapper 생성 시간 + Wiring Mapper 생성 시간) ÷ 전체 초기화 시간 × 100 = 20.5~21.4%**였다. 이는 초기화 비용의 비중이며, 재사용으로 줄어든 시간이나 개선율이 아니다. 기존 재사용을 유지한 채 계측을 추가했으므로 **초기화 최적화 전후 단축 시간은 미측정**이다. | **계측 코드 반영 완료**. 폭주 접수 핸들러와 General·Cost Optimizer Wiring에 `order_jackson_mapper_init` 로그를 추가했다. General 폭주 접수 CloudWatch 초기화 표본 4건을 확보했다. Mapper·Validator 재사용은 기존 구성을 유지했다. |
| 4. 복잡한 시작 작업 분리 | 폭주 상태 조회·접수가 공용 서비스를 조립하며 각 경로에 불필요한 소비 단계 의존성까지 초기화했다. | 상태 조회는 조회 서비스, 접수는 접수 서비스를 조립하도록 Wiring을 분리했다. 소비는 Catalog 조회·주문·Outbox 저장 구성을 계속 사용한다.                        | **General·Cost Optimizer 폭주 접수·조회에 적용**, Best Practice는 Cost Optimizer 구성을 재사용한다. 경로별 필수 설정만으로 핸들러 초기화를 확인했으며, 다른 주문 어댑터의 시작 작업 분리는 이번 변경 범위에 없다. | 상태 조회·접수의 공용 서비스 조립을 **`statusQuery()`·`enqueueService()` 경로별 조립**으로 변경했다. Catalog·주문·Outbox 설정 없이 접수 핸들러가 초기화되는 것을 로컬에서 확인했다. **조립 클래스 수·초기화 시간·HTTP 응답 시간의 변경 전후 수치는 미측정**이다. | **경로별 Wiring 분리 코드 반영·로컬 검증 완료**. General·Cost Optimizer의 상태 조회는 `statusQuery()`, 주문 접수는 `enqueueService()`를 사용한다. Best Practice는 Cost Optimizer 구성을 재사용한다. 이 변경만의 AWS 지연 개선 폭은 미측정이다. |
| 5. 데이터 연결 재사용 | Wiring과 공통 플랫폼에서 DynamoDB SDK·HTTP 및 SQS 클라이언트를 실행 환경 안에서 재사용했다. | 현재 프로젝트 내부에서는 DynamoDB SDK·HTTP 및 SQS 클라이언트가 :wiring 모듈 안에 모두 재사용하는 코드가 존재하여 변경하지 않았다.                         | 미측정 | 미측정 | 미측정 |
| 6. Provisioned Concurrency·SnapStart | 개발 환경의 해당 주문 경로는 게시 버전·별칭을 통해 SnapStart를 사용했다. | Provision Concurrency 관련 기록은 :order 모듈 내부에서 테스트하지 않고 :user 모듈 안에서 측정한 기록이 있음으로, 현재 문서에는 기록하지 않는다.              | 미측정 | 미측정 | 미측정 |
| 7. 공통 의존성의 복잡성 관리 | 루트·모듈별 BOM과 SDK 직접 버전, Apache·Netty 제외 규칙이 흩어져 있었고 함수별 fat JAR에 SDK가 중복 포함됐다. | 루트 BOM `2.42.4`와 Apache·Netty·DynamoDB Enhanced 제외 규칙으로 통일했다. General 수동 배포에서는 공용 SDK JAR 32개를 공유 Layer로 분리했다. | **Order 전체에 공통 Gradle 정책 적용**. 백엔드 SDK 사용 클래스패스 265개의 버전 일치를 확인했다. General Lambda 20개는 동일 SDK Layer를 참조해 함수 패키지 간 SDK 중복을 줄였다. | 백엔드 소스의 SDK 버전 선언 **5종 → 루트 BOM 1종(`2.42.4`)**으로 통일. 런타임 클래스패스 **671개 점검**, SDK 사용 **265개 모두 동일 버전 해석** 확인. General 공용 SDK **32 JAR → 공유 Layer 1개**, Lambda **20개**가 참조. 별도 로컬 폭주 두 함수의 SDK 포함 ZIP → SDK 분리 ZIP + Layer 업로드 합계 **31.97 → 21.92 MiB**, **10.04 MiB(31.4%) 감소**(원본 바이트 기준, MiB 표시 반올림). 함수·Layer 간 중복 클래스는 각각 **0개**(`module-info.class` 제외). | **공통 Gradle 정책 및 General 공유 Layer 반영 완료**. 루트 SDK BOM `2.42.4`와 공통 제외 규칙을 적용했다. General 수동 배포에서는 SDK JAR 32개를 `memeowhub-order-aws-sdk-dev:1` Layer로 분리했으며, Lambda 20개가 공유 Layer를 참조한다. |
| 8. Java `lib/` ZIP 구조 | 각 함수의 코드와 의존성을 합친 fat JAR을 업로드했다. | General 수동 배포를 함수별 `lib/` ZIP과 공유 SDK Layer ZIP 구성으로 전환했다. 폭주 접수·소비는 별도 ZIP 비교 산출물로 검증했다.                      | **General 배포 패키징 전환**. 함수 ZIP 11개와 Layer 1개의 총 업로드는 66,610,415 bytes다. 대표 일반 주문 준비에서 요청 실행 시간 중앙값 21.9%, HTTP 응답 21.5%, 주문 확인 18.2% 감소를 관측했다. 전체 어댑터의 성능 개선율은 미측정이다. | 일반 주문 준비 `POST /prepare`의 fat JAR v26 → ZIP + Layer v27: 초기화 시간 중앙값 **1,876.01 → 1,682.97 ms**(각 2건, **−193.04 ms·10.3%**), 요청 실행 시간 **1,699.14 → 1,327.59 ms**(**−371.55 ms·21.9%**), HTTP 응답 **4,398.50 → 3,453.50 ms**(**−945.00 ms·21.5%**), 요청 시작 → 주문 확인 **6,320.50 → 5,172.00 ms**(**−1,148.50 ms·18.2%**), 과금 시간 **1,831.50 → 1,451.00 ms**(−380.50 ms·20.8%), 최대 메모리 **178 → 174 MB**. 복원 시간 중앙값 **434.96 → 398.48 ms**(−36.48 ms·8.4%), 최대값 **613.88 → 632.45 ms**(+18.57 ms). 호출 각 4건, 성공 **4/4 → 4/4**. 별도 로컬 폭주 두 함수 업로드 합계 **35.72 → 31.97 → 21.92 MiB**(fat JAR → ZIP → ZIP + Layer). ZIP과 Layer 각각의 지연 효과는 분리하지 않았다. | **General 수동 배포 반영·일반 주문 준비 호출 검증 완료**. 함수 ZIP 11개와 공유 SDK Layer ZIP 1개를 업로드했다. `PrepareOrderLineHandler` 게시 버전 `27`·`live`에서 함수 ZIP 5,742,139 bytes와 SDK Layer 12,012,701 bytes 구성을 사용했고, 주문 준비 4건 모두 HTTP 200 및 300초 내 주문 확인에 성공했다. 폭주 경로는 별도 배포·검증 범위다. |

**최종 결론.** General의 함수 ZIP + 공유 SDK Layer 배포에서 SDK 중복을 줄였고, 일반 주문 준비 4건 모두 주문 상세 조회까지 성공했다. 요청 실행 시간과 주문 확인 시간의 중앙값은 각각 21.9%, 18.2% 낮았다. 한편 ZIP + Layer의 최고 복원 시간은 632.45 ms로 fat JAR의 613.88 ms보다 길었다. 스택 재생성 전후 게시 버전을 비교했고 초기화는 구성별 2건, 호출은 구성별 4건이다. 관측한 차이에서 Layer 단독 효과, 운영 P95, 실제 비용 절감 폭은 확인할 수 없다.

측정의 한계와 후속 검증 계획은 [비판적 검토: 문제점 / 해결 방안 / 해결점](order-lambda-fat-jar-critical-review.md)에 별도로 정리했다.
