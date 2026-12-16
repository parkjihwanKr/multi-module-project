# 도메인별 Lambda ZIP과 Layer 배포 비교

[Order Lambda fat JAR 경량화 및 시작 지연 비교](../order/docs/order-lambda-fat-jar-size-baseline.md)를 기준으로 배포 산출물의 변경과 측정 결과를 정리했다. **Order는 fat JAR, 단독 ZIP, ZIP + Layer의 세 구성을 비교했다. 다른 Java 도메인의 공통 전환 경로는 fat JAR에서 ZIP + Layer로 한 번에 변경하는 방식이다.** 단독 ZIP의 효과를 따로 측정한 기록은 아래 Order 비교에 해당한다.

## 전환 경로 비교

| 구분 | 시작 구성 | 중간 비교 | 최종 배포 구성 | 확인된 이점 |
| --- | --- | --- | --- | --- |
| **Order** | 함수와 의존성을 합친 fat JAR | AWS SDK까지 함수 ZIP의 `lib/`에 담은 **단독 ZIP**으로 별도 비교 | General 수동 배포는 함수 ZIP 11개와 공유 SDK Layer ZIP 1개. Best Practice는 함수 ZIP 2개와 전용 공유 SDK Layer ZIP 1개. 공통 CI·Burst·Cost Optimizer 경로는 산출물별 Layer를 연결 | 로컬 폭주 접수·소비 비교에서 단독 ZIP으로 바꿨을 때의 크기 변화와 SDK를 Layer로 분리했을 때의 추가 변화를 각각 확인했다. General 수동 배포는 함수 여러 개의 SDK를 한 Layer로 공유한다. |
| **Order 이외 Java Lambda** | 함수와 의존성을 합친 fat JAR | 단독 ZIP 단계 생략 | 핸들러·내부 모듈·기타 외부 라이브러리를 담은 함수 ZIP과 AWS 관련 라이브러리를 담은 Layer ZIP을 함께 업로드 | 함수 ZIP에서 AWS 관련 라이브러리 용량을 분리하고, 동일 산출물 키를 사용하는 함수가 Layer 버전을 공유한다. Cart와 Payment에서는 두 파일의 합계도 감소했다. |

단독 ZIP은 핸들러와 의존 JAR을 `lib/` 아래에 함께 둔다. 공통 ZIP + Layer 빌드는 어댑터의 `runtimeClasspath`에서 Maven 그룹이 `software.amazon.awssdk` 또는 `com.amazonaws`인 외부 라이브러리를 골라 Layer의 `java/lib/`에 넣는다. 함수 ZIP의 `lib/`에는 `handler.jar`, 내부 프로젝트 JAR, Jackson 등 나머지 의존 JAR이 들어간다. Order 전용 공유 Layer 작업은 `software.amazon.awssdk` 그룹을 모은다. [공통 Gradle 설정](../gradle/lambda-layer.gradle#L11) · [Order General 패키징](../gradle/order-general-lambda.gradle) · [Order Best Practice 패키징](../gradle/order-best-practice-lambda.gradle)

공통 업로드 경로는 Layer ZIP을 먼저 S3에 올린다. 함수 키가 `*.layered.zip`이면 CloudFormation은 해당 키에 `.layer.zip`을 붙여 Layer 산출물을 찾고 함수에 연결한다. 같은 템플릿에서 동일한 산출물 키를 쓰는 여러 함수는 하나의 Layer 버전을 참조한다. 산출물 키가 다른 어댑터는 각 키에 대응하는 Layer를 사용한다. [S3 업로드 스크립트](../scripts/upload-layered-lambda.sh) · [Cart CloudFormation](../infra/cfn/cart/cart.yml#L42)

## 실제 크기 비교

아래 값은 압축된 파일의 실제 크기다. **업로드 합계는 함수 ZIP과 Layer ZIP을 모두 더한 값**이며, 여러 함수가 같은 Layer를 쓰는 비교에서는 공유 Layer ZIP을 한 번만 더한다. `MiB`는 1,048,576바이트 기준이며, 비율은 반올림 전 바이트로 계산했다.

| 비교 대상 | 기존 fat JAR | 단독 ZIP | 최종 함수 ZIP | Layer 포함 업로드 합계 | 기존 대비 변화 |
| --- | ---: | ---: | ---: | ---: | --- |
| Order 폭주 접수·소비 2개 합계 | 35.72 MiB | 31.97 MiB | 11.88 MiB | 21.92 MiB | fat JAR 대비 총 업로드 약 **38.6%**, 단독 ZIP 대비 **31.4% 감소** |
| Cart 메인 어댑터 | 11.95 MiB | 단계 생략 | 4.48 MiB | 10.78 MiB | 함수 산출물 **62.6%**, 총 업로드 **9.8% 감소** |
| Payment 메인 어댑터 | 17.91 MiB | 단계 생략 | 5.18 MiB | 16.04 MiB | 함수 산출물 **71.1%**, 총 업로드 **10.5% 감소** |

Order의 첫 행은 기준선 문서에 기록된 **로컬 폭주 접수·소비 실험**이다. General 수동 배포 기록은 별도로, 함수 ZIP 11개 **54,597,714바이트**와 공유 SDK Layer ZIP 1개 **12,012,701바이트**를 S3에서 확인했다. 당시 문서는 General 함수 **20개**가 공용 SDK Layer를 참조한다고 기록했다. Cart와 Payment는 같은 소스에서 fat JAR와 ZIP + Layer를 빌드한 결과다. [Order 로컬 패키지 비교](../order/docs/order-lambda-fat-jar-size-baseline.md#L307) · [Order General S3 실측](../order/docs/order-lambda-fat-jar-size-baseline.md#L453)

Order General의 일반 주문 준비 호출에서 요청 실행 시간 중앙값은 **1,699.14 → 1,327.59 ms**, HTTP 응답 시간 중앙값은 **4,398.50 → 3,453.50 ms**였다. fat JAR v26과 ZIP + Layer v27에서 각각 4건을 관측한 기록이다. Layer만의 효과와 운영 P95는 분리 측정되지 않았으며, 다른 도메인의 콜드 스타트·요청 지연·청구 금액 전후 비교도 미측정이다. [Order 요청·초기화·복원 실측](../order/docs/order-lambda-fat-jar-size-baseline.md#L453)

## 도메인별 배포 단위와 이점

아래 크기는 로컬에 빌드된 **핸들러가 있는 Java 어댑터 산출물 65쌍**을 읽은 값이다. 범위는 도메인 안에서 개별 어댑터의 최소와 최대 규모를 뜻한다. 업로드 합계는 같은 어댑터에서 나온 함수 ZIP과 Layer ZIP으로 계산한다. Cart·Payment와 위 Order 실험 외에는 같은 소스의 fat JAR 대비 절감률을 미측정으로 둔다.

| 도메인 | 함수 ZIP / Layer ZIP (MiB) | 적용 단위와 이점 |
| --- | ---: | --- |
| [Cart](../infra/cfn/cart/cart.yml) | 4.48 / 6.30 | 일반·Burst의 각 템플릿에서 함수 3개가 같은 ZIP·Layer를 참조한다. 대표 어댑터의 총 업로드 절감을 확인했다. |
| [Chatbot](../infra/cfn/chatbot/chatbot.yml) | 3.04 / 17.94 | 함수 4개가 같은 ZIP·Layer를 참조한다. 17.94 MiB의 AWS 관련 라이브러리를 함수 ZIP 밖에서 관리한다. |
| [Comment](../infra/cfn/comment/comment.yml) | 5.47 / 10.63 | 함수 12개가 같은 ZIP·Layer를 참조한다. 하나의 어댑터 산출물에 Layer 버전 하나를 연결한다. |
| [Commerce Catalog](../infra/cfn/commercecatalog/commerce.catalog.yml) | 2.97~3.90 / 6.30~12.99 | API·검색·Stream·Consumer·Scheduler의 산출물 5개가 각자의 런타임 의존성을 사용한다. 검색 Layer의 의존성을 카탈로그 API의 Layer에 넣을 필요가 없다. 일반·Burst·Cost Optimized 템플릿에 적용했다. |
| [Emoji](../infra/cfn/emoji/emoji.yml) | 5.19 / 10.63 | 함수 11개가 같은 ZIP·Layer를 참조한다. 공용 AWS 라이브러리를 분리하면서 두 내부 DynamoDB 모듈은 함수 ZIP에 함께 보존한다. |
| [Emoji Item Entitlement](../infra/cfn/emoji-item-entitlement/emoji-item-entitlement.yml) | 2.84~3.38 / 6.30~7.02 | 일반·Burst의 보유 목록 조회 함수에 Layer를 연결한다. Consumer도 로컬 ZIP을 생성하며, 이 두 템플릿의 조회 Lambda와는 별도 산출물이다. |
| [File](../infra/cfn/file/file.yml) | 2.63~4.34 / 6.30~14.47 | HTTP·업로드 완료 등록·파일 이벤트를 3개 산출물로 배포한다. 이벤트 어댑터의 Layer와 HTTP Layer의 의존성 범위를 분리한다. |
| [Inventory](../infra/cfn/inventory/inventory.yml) | 2.88~3.36 / 7.02 | Stream과 Consumer의 Layer를 각각 연결한다. Burst 함수 4개는 이 두 산출물을 사용한다. |
| [Meme](../infra/cfn/meme/meme.yml) | 4.58 / 9.92 | 함수 9개가 같은 ZIP·Layer를 참조한다. |
| [Meme Emoji](../infra/cfn/memeemoji/memeemoji.yml) | 5.60 / 10.63 | 함수 14개가 메인 ZIP·Layer를 공유한다. 자체 핸들러가 없는 로컬 어댑터 4개는 크기 집계에서 제외했다. |
| [My Page](../infra/cfn/mypage/mypage.yml) | 4.51 / 10.85 | 조회 Lambda의 AWS 라이브러리 10.85 MiB를 함수 ZIP 밖에 둔다. |
| [Notification](../infra/cfn/notification) | 2.93~4.54 / 6.30~7.02 | HTTP·Stream·Consumer와 일반 메일·결제 메일이 각 산출물의 Layer를 사용한다. HTTP와 메일·이벤트의 의존성을 따로 관리한다. |
| [Order](../infra/cfn/order) | 3.07~5.32 / 6.30~11.81 | 이 범위는 공통 어댑터 ZIP 12쌍의 로컬 크기다. General 수동 배포와 Best Practice는 각각 별도 공유 SDK Layer를 사용한다. Blue–Green Python 라우터는 `bootstrap.py`를 함수 ZIP에, `router.py`를 Layer에 넣는다. |
| [Payment](../infra/cfn/payment) | 4.46~5.19 / 10.85 | 결제 API·이벤트·Burst 결제 확인이 서로 다른 산출물을 사용한다. 대표 결제 API의 함수 ZIP과 총 업로드 절감을 확인했다. |
| [Post](../infra/cfn/post/post.yml) | 4.76 / 9.92 | 함수 8개가 같은 ZIP·Layer를 참조한다. |
| [Product](../infra/cfn/product) | 2.97~4.87 / 4.56~9.92 | 기존 API·CRUD·Query·Stream·Consumer의 산출물 5개가 각자의 Layer를 사용한다. 일반·Burst 모두 조회와 변경·이벤트에 필요한 의존성을 패키지별로 관리한다. |
| [Promotion](../infra/cfn/promotion) | 2.85~5.09 / 4.56~13.67 | API·등록·조회·성능 처리·Stream·Consumer·Scheduler의 산출물 7개에 Layer를 연결한다. 타임세일 Python 구성은 `runtime.py`를 함수 ZIP에, `lifecycle.py`를 Layer에 넣는다. |
| [Reaction](../infra/cfn/reaction/reaction.yml) | 5.40 / 9.92 | 함수 4개가 같은 ZIP·Layer를 참조한다. |
| [Reservation](../infra/cfn/reservation) | 2.87 / 7.02 | 일반 함수 2개와 Burst 함수 4개가 각 템플릿의 이벤트 ZIP·Layer를 공유한다. |
| [User / Auth](../infra/cfn/user) | 0.59~6.09 / 0.42~14.47 | User API·인증·이벤트에 8개, Cognito 트리거에 3개 산출물을 연결한다. 인증과 이벤트마다 필요한 라이브러리를 별도 Layer로 관리한다. |
| [Session](../infra/cfn/session) / [Commerce Metric](../infra/cfn/commercemetric) | 해당 없음 | 자체 Lambda 산출물이 없다. Session Authorizer의 변경은 User 배포에 포함되고, Commerce Metric 스택은 DynamoDB 테이블을 관리한다. |
| [Commerce Catalog Outbox](../commerce-catalog-outbox) / [Common](../common) | 해당 없음 | 다른 도메인의 런타임 의존성에 포함되는 내부 라이브러리로, 독립 Lambda 산출물이 없다. |
| [Platform 운영 Lambda](../infra/cfn/platform.yml) | 미측정 | 외부에서 제공받는 `ProvisionedConcurrencySetter` 산출물에 CloudFormation으로 Layer를 연결할 수 있다. 이 저장소의 Java ZIP 빌드에는 포함되지 않는다. |

함수 ZIP을 따로 구성하면서 내부 JAR 2개가 같은 `ddb-0.0.1-SNAPSHOT.jar` 이름을 쓰는 문제가 드러났다. 파일명에 Gradle 프로젝트 경로를 붙여 AWS DynamoDB 클라이언트 모듈과 Lambda Streams 변환 모듈을 동시에 보존했다. 영향을 받은 어댑터 13개의 ZIP에서 두 JAR이 함께 포함된 것을 확인했다. [Gradle 파일명 규칙](../gradle/lambda-layer.gradle#L51)

검증 범위는 저장소의 배포 설정, 로컬 산출물, Order 기준선에 기록된 AWS 실측이다. 전체 도메인 Layer 전환 후의 AWS 배포 상태와 런타임 개선 폭은 미측정이다.
