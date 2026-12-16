# 비용 절감형 이모지 주문 배포와 최소 조건 측정

비용 절감형 dev에서는 1·10·50건의 접수와 주문 준비를 측정한다. 100건 비교는 후속 인프라 최적화 단계에서 별도로 진행한다. 실제 결과와 판정 기준은 [비용 절감형 dev 실측 결과](../../order/docs/burst-emoji-item-order-comparison.md#비용-절감형-dev-실측-결과)를 참고한다.

## 도메인별 별도 템플릿

| 담당 | 전용 템플릿 | 작업 |
| --- | --- | --- |
| Session | `infra/cfn/session/cost-optimized-session.yml` | 기존 Session 본체·GSI를 온디맨드로 전환 |
| CommerceCatalog | `infra/cfn/commercecatalog/cost-optimized-commerce.catalog.yml` | 기존 Catalog 본체·GSI를 온디맨드로 전환. Catalog Outbox는 PROVISIONED 1/1 유지 |
| 기존 Order 소유 데이터 | `infra/cfn/order/cost-optimized-order.yml` | 기존 Orders·GSI 6개·Order Outbox를 온디맨드로 전환. 다른 기존 리소스와 파라미터 유지 |
| 전용 접수·소비 | `infra/cfn/order/cost-optimized-emoji-item-order.yml` | 별도 API·온디맨드 접수/재시도 테이블·FIFO/DLQ·Lambda 5개 |

general 템플릿은 보존한다. 소유 스택의 리소스 ID와 데이터를 유지하고 별도 전용 템플릿으로 갱신한다. Orders/Outbox를 1 RCU/WCU로 남겨 두었던 이전 구성은 목표 부하의 비용 비교에 불충분했다. 새 구성은 이 저장소들도 포함한다. 온디맨드만으로 처리량이나 최소 비용을 보장하지 않는다.

기본 소비 후보는 최대 동시성 **32 / 배치 10**, Java 17 ARM64 1536MB·30초, SnapStart이며 PC·RC는 설정하지 않는다. FIFO 그룹은 **구매자·상품 단위**다. 같은 구매자·상품의 순서는 유지하고 다른 구매자는 병렬 소비한다. 멱등 키와 메시지 중복 제거 ID는 유지한다. 그룹 방식 변경 전에 이전 큐와 발행 복구 작업을 소진해야 한다. 동일 구매자의 중복 구매를 정상 성공 부하로 사용하지 않는다.

## 배포

기존 Session·User·Catalog·Order 소유 스택이 먼저 있어야 한다. 기본 dev 스택은 `memeowhub-session-dev`, `memeowhub-user-dev`, `memeowhub-commerce-catalog-dev`, `memeowhub-order-dev`다. 필요하면 전체 스크립트의 `-SessionStackName`, `-UserStackName`, `-CatalogStackName`, `-OrderStackName`으로 지정한다.

순서는 **사전 확인 → Session → Catalog → 기존 Order 데이터 용량 → User 인증 → 전용 Order**다. User는 기존 템플릿을 유지하고 인증/refresh JAR만 갱신한다. File·Emoji·결제 인프라는 갱신하지 않는다. 테스트는 새 전용 API로 보내고 실제 주문 GET은 기존 Order API로 확인한다.

```powershell
# 읽기 전용 확인. 빌드·업로드·스택 변경·주문 없음.
& 'C:/Users/user/intellij-workspace/multi-module-project/scripts/burst-cost-optimizer-emoji-item/deploy-all.ps1' -AllowedOrigin https://memeowhub.com -CheckOnly

# 전용 스택 최초 생성. 공유 도메인은 위 전용 템플릿으로 갱신.
& 'C:/Users/user/intellij-workspace/multi-module-project/scripts/burst-cost-optimizer-emoji-item/deploy-all.ps1' -AllowedOrigin https://memeowhub.com

# 이후 재배포. 후보별 동시성·배치를 지정한다.
& 'C:/Users/user/intellij-workspace/multi-module-project/scripts/burst-cost-optimizer-emoji-item/deploy-all.ps1' -AllowedOrigin https://memeowhub.com -UpdateExisting -ConsumerMaxConcurrency 8 -ConsumerBatchSize 10

# 공유 도메인을 준비한 뒤 전용 Order의 다음 후보만 갱신
& 'C:/Users/user/intellij-workspace/multi-module-project/scripts/burst-cost-optimizer-emoji-item/deploy-order.ps1' -AllowedOrigin https://memeowhub.com -UpdateExisting -ConsumerMaxConcurrency 4 -ConsumerBatchSize 10
```

각 스크립트는 `-Region`, `-Profile`, `-DeployEnv`를 지원한다. 사전 확인 실패 후 개별 배포를 이어서 실행하지 않는다. 콘솔에 소스를 붙여 넣을 때에도 저장소 절대 경로를 사용한다. 파일 실행을 권장한다.

기존 파라미터·비밀은 UsePreviousValue로 보존한다. 큰 템플릿은 실제 배포 단계에서 S3로 올린 후 검증하고 변경 세트를 생성한다. CheckOnly는 업로드를 수행하지 않는다. 예상하지 않은 삭제·교체는 실행 전에 차단한다. Lambda Version/API Deployment 교체는 허용한다. 최종 `All deployments completed.`를 확인한다. 변경 세트가 CREATE_COMPLETE/AVAILABLE인 것만으로 적용 완료는 아니다.

`deploy-all.ps1`과 `restore-all.ps1`은 적용 전에 주요 인프라 스펙의 현재 값과 예정 값을 표로 표시한다. `Y/y`는 적용, `N/n`은 취소다. `-CheckOnly`는 확인 입력 없이 조회만 한다. 적용을 선택했지만 모든 대상 스택의 변경 세트가 비어 있으면 마지막에 예외를 출력한다.

`deploy-all.ps1`에서 배포 오류가 발생하면 이번 실행에서 업데이트한 기존 스택을 역순으로 복원한다. 업데이트 직전의 템플릿과 변경 대상 파라미터 값을 사용하며, CloudFormation이 이미 롤백을 완료한 스택은 건너뛴다. 복원에도 삭제·교체 검사가 적용된다. 복원할 수 없는 스택은 오류와 원본 템플릿 경로를 출력하고 다음 스택의 복원을 시도한다. 새 전용 스택과 S3 업로드는 이 복원 범위에 포함되지 않는다.

전용 테이블·큐는 Retain이며 스택 삭제 후에도 남을 수 있다. 재시도 테이블은 자동 TTL이 없어 정리 정책이 필요하다. 기존 Orders의 만료 소비자는 유지되므로 긴 테스트 중 만료·후속 작업의 부하와 비용도 함께 해석한다.

### 공유 스택 기본 스펙 복원

백엔드 저장소 루트에서 실행한다.

```powershell
.\scripts\burst-cost-optimizer-emoji-item\restore-all.ps1 -CheckOnly
.\scripts\burst-cost-optimizer-emoji-item\restore-all.ps1
```

기존 Order, Commerce Catalog, Session 스택에 각각 기본 `order.yml`, `commerce.catalog.yml`, `session.yml`을 순서대로 적용한다. 공유 테이블은 기본 프로비저닝 설정으로 돌리고, 기존 아티팩트 키·비밀·연동 파라미터는 재사용한다. 기본 Order 템플릿은 `deploy-order.ps1`의 `-Burst` 미지정 기준이다. User 인증 Lambda와 전용 Cost Optimizer Order 스택은 복원 범위 밖이다.

`-CheckOnly`는 기존 스택·테이블·S3 버킷을 조회한다. 실제 복원은 스택별 CloudFormation 변경 세트를 생성해 검사한 뒤 적용한다. 삭제 또는 허용 목록 밖의 교체가 감지되면 해당 변경 세트 실행 전에 중단한다. 앞 단계가 성공했다면 해당 변경은 적용된 상태로 남는다.

## 정상 부하 데이터

**여러 구매자·동일 상품**을 사용한다. 총 요청 수만큼 서로 다른 구매자가 필요하다. 한 구매자에게 새 키로 동일 상품을 반복 주문해 목표 RPS를 만들지 않는다. 구매자들은 해당 상품을 구매할 수 있는 상태여야 하며 동일 구매자·상품을 다음 후보 실행에 재사용하지 않는다.

인증 파일은 다음 형태다. 실제 파일은 저장소 밖에 보관하고 커밋하지 않는다. 도구는 쿠키를 결과에 기록하지 않는다.

```json
[
  {"sub": "buyer-001", "cookie": "__Host-sessionId=실제값1"},
  {"sub": "buyer-002", "cookie": "__Host-sessionId=실제값2"}
]
```

## 1 WCU 환경에서 Mock 구매자 99쌍 준비

백엔드 저장소 루트에서 실행한다. Python 표준 라이브러리와 AWS CLI를 사용하며 `Join-Path`는 사용하지 않는다.

```powershell
# 로컬 JSON 생성. AWS에 쓰지 않는다.
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py generate

# 실제 dev 테이블에 순차 삽입. 기본 AWS 자격 증명을 사용한다.
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py insert

# 특정 AWS 프로필을 사용한다면 위 insert 대신 실행한다.
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py insert --profile MY-PROFILE
```

`scripts/mock-data/`에 다음 파일을 생성한다. 실제 쿠키를 포함하므로 해당 디렉토리는 Git에서 제외한다.

| 파일 | 내용 |
| --- | --- |
| `insert-mock-user-dev.json` | `memeowhub-users-dev`에 넣을 AttributeValue 형식 행 99개 |
| `insert-mock-session-dev.json` | `memeowhub-sessions-dev`에 넣을 AttributeValue 형식 행 99개 |
| `actors-dev.json` | 부하 도구에 전달할 사용자 sub와 원본 세션 쿠키 99개 |
| `manifest-dev.json` | 생성 시각, 만료 시각, 실행 식별자, 파일 검증 해시 |

Session 테이블명은 실제 템플릿의 **복수형 `memeowhub-sessions-dev`**으로 고정한다. User의 `sub`와 Session의 `userSub`는 쌍마다 같고, 사용자 간에는 sub·이메일·pubId·세션이 다르다. 구매자 권한은 `ROLE_USER`로 생성한다. Session에는 서버와 동일한 SHA-256/base64url 해시를 저장하고 원본 `__Host-sessionId` 쿠키는 actors 파일에만 저장한다.

각 행은 보수적인 JSON 크기 기준으로도 1 KB 이하인지 검사한다. 각 쌍은 User 1건 → Session 1건 → Session GSI 반영 확인 순서로 처리한다. 기본은 1 WCU 환경을 위한 순차 처리다. `insert --batch-size 5`는 최대 5쌍을 병렬 등록하며, 한 묶음의 GSI 확인을 마친 뒤 다음 묶음을 시작한다. 묶음 간 최소 시작 간격은 기본 1.2초다. 스로틀이나 일시적인 AWS 오류는 지수 백오프와 지터로 재시도한다.

중단되면 **같은 파일로 `insert`를 다시 실행**한다. 조건부 삽입으로 기존 행을 덮어쓰지 않으며, 이미 들어간 행은 내용을 확인하고 건너뛴다. User만 들어간 쌍도 이어서 완성한다. 다른 내용의 행과 충돌하면 중단한다. 재시도 예산은 AWS 호출당 기본 900초이며 `--retry-budget-seconds`로 조정한다. 자격 증명·권한 등 영구 오류는 해결 후 재실행한다. JSON은 일괄 BatchWrite 요청이 아닌 행 배열이며 이 도구로 삽입한다.

세션 유효 기간은 생성 시점부터 기본 24시간(`--ttl-hours`)이다. 현재 서버 계약에 맞춰 `expiresAt`은 밀리초로 저장하므로 DynamoDB TTL에 의한 자동 삭제를 가정하지 않는다. `mockRunId`로 생성분을 식별할 수 있다. 이 데이터는 주문 인증용이며 Cognito 계정을 생성하지 않는다. `refreshToken`은 명시적인 Mock 값이므로 로그인 갱신 테스트에는 사용할 수 없다.

`replace --suffix <기존> --new-suffix <신규>`는 기존 파일에서 확인한 dev Mock User·Session만 조건부로 삭제하고 같은 수의 새 구매자를 등록한다. 두 dev 테이블에 대한 `dynamodb:DeleteItem` 권한이 필요하다. 세션 해시가 바뀐 쌍은 삭제 없이 중단한다. 이미 삭제된 행은 건너뛰므로 실패 후 같은 명령으로 재개할 수 있다. 부하 실행기에는 신규 suffix의 `actors` 파일을 지정한다.

1·10·50건을 순서대로 실행하려면 고유 구매자 61명이 필요하다. 후속 인프라 최적화 단계에서 동일 상품 100건을 비교할 때는 `generate --count 100`으로 별도 세트를 준비할 수 있다. 99쌍과 기존 테스트 구매자의 유효한 원본 쿠키를 합쳐 100명을 구성하는 방법도 있다.

```powershell
$env:MEMEOWHUB_SESSION_COOKIE = '__Host-sessionId=현재_사용자의_원본_쿠키'
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py generate --directory scripts/mock-data/with-existing --existing-sub CURRENT-USER-SUB
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py insert --directory scripts/mock-data/with-existing
Remove-Item Env:MEMEOWHUB_SESSION_COOKIE
```

기존 행의 해시인 `sessionId`로 원본 쿠키를 대신할 수 없다. 생성된 `actors-dev.json`을 부하 명령의 `-ActorsPath` 또는 `--actors`에 지정한다. 동일 상품의 반복 비교에는 중복 구매 제한을 고려하여 새로운 구매자나 다른 상품을 사용한다. 이미 만들어진 파일은 재생성으로 덮어쓰지 않으므로 새 데이터가 필요하면 다른 `--directory`를 지정한다.

### 기존 Mock User의 Session을 5개씩 등록

만료된 `v3` 세트의 기존 User 500명에 대응하는 새 Session은 다음 명령으로 등록한다. `refresh-mock-sessions --batch-size 5`는 최대 5개 Session을 조건부 삽입하고, 해당 묶음의 Session GSI 확인이 모두 끝나면 다음 묶음을 처리한다. `insert`와 `refresh-mock-sessions`의 `--batch-size` 기본값은 1이며 1~25를 지정할 수 있다. 묶음 간 최소 시작 간격은 `--pair-interval-seconds`(기본 1.2초)로 조정한다.

```powershell
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py refresh-mock-sessions `
  --suffix v3 `
  --refreshed-suffix v3-refresh-20261118 `
  --ttl-hours 24 `
  --batch-size 5 `
  --region ap-northeast-2
```

User는 생성하지 않으며, 기존 User의 Mock 식별 정보와 권한을 확인한 후 빈 Session 키에만 삽입한다. 다른 Session이 존재하면 덮어쓰지 않고 건너뛴다. 생성된 원본 쿠키는 `scripts/mock-data/actors-dev-v3-refresh-20261118.json`에 저장된다. 중단 시 같은 명령으로 재개하고, 새 세트가 필요하면 새 `--refreshed-suffix`를 지정한다.

## 비용 절감형 1·10·50건 측정

PowerShell 호환 진입점은 공통 Python 실행기에 1·10·50건을 각 1회 실행하도록 전달한다. `-Mode optimizer`는 전용 스택의 `OrderApiBaseUrl`을 사용하고, `-Mode baseline`은 기존 Order 접수 경로를 사용한다. 주문 상세는 두 모드 모두 기존 Order API에서 확인한다.

동일 상품의 세 부하에 구매자 구간 0, 1, 11을 사용한다. 모드별로 서로 다른 구매자 세트를 준비하고, 이전 실행의 큐와 DLQ를 확인한 뒤 다음 부하를 보낸다. 실행 폴더에는 부하별 원본과 `comparison-v2.json`이 저장된다. 1·10·50·100 API를 각 5회 실행하는 공통 경로는 [폭주 비교 실행](../burst-emoji-item/README.md)을 따른다.

```powershell
.\scripts\burst-cost-optimizer-emoji-item\run-load-comparison.ps1 -Mode optimizer -Profile MY-PROFILE `
  -ActorsPath 'C:/private/actors.json' -ItemId EMOJI-ID -UnitPrice 100 -OutputDirectory 'C:/private/order-benchmarks'

# CloudWatch 반영 후 읽기 전용 사용량 근거 수집
python scripts/burst-cost-optimizer-emoji-item/capture-metrics.py --result C:/private/order-benchmarks/RUN/optimizer-50.json --output C:/private/order-benchmarks/RUN/metrics-50.json --profile MY-PROFILE
```

API 주소·상품 ID·가격·프로필은 실제 값으로 바꾼다. `--seconds 1`은 단발 폭주이며 지속 처리 능력의 증거가 아니다. 지속 부하는 실행 시간을 늘리고 그만큼의 고유 구매자를 준비한다. 기본 관측 제한 600초는 SLA가 아니며 미확인은 실패 주문과 구분한다. `--observation-seconds`, `--poll-rps`, `--intake-attempts`를 설정할 수 있다. 재시도는 같은 키·본문·구매자로 수행하고 추가 HTTP 호출 수를 기록한다.

실제 초별 최초 발송 수, 접수 시도 수, 최종 성공·실패·미확인, 완료 관측 지연, 관측 완료 처리량을 기록한다. 상태와 주문 ID·멱등 키가 일치해야 성공으로 인정한다. 관측 GET의 읽기 부하와 조회 지연도 포함된다. 테스트 간 큐·DLQ·복구 작업 잔량을 확인하고 순차 실행한다. 기존 단일 쿠키용 부하 스크립트와 결과를 혼용하지 않는다.

### 공통 계측과 DLQ 알림

세 구성은 `scripts/burst-emoji-item/run-load-comparison.py`로 비교한다. `--capture-metrics`는 실행별 CloudWatch 자료를 저장한다. 기본 검색 대상은 dev 공유 Order·Session·Catalog·User 스택이며 Cost Optimizer와 Best Practice 모드에는 각각 전용 Order 스택을 추가한다. 사용자 지정 스택이나 dev 외 환경을 측정할 때는 `--metric-stacks`에 대상 전용 스택과 공유 스택을 모두 지정한다.

FIFO 후보는 기존 배포 경로에서 설정한다. Cost Optimizer의 기존 배포 옵션은 `-ConsumerMaxConcurrency`와 `-ConsumerBatchSize`다. Best Practice에서는 해당 배포 경로의 메인 FIFO 소비 매핑을 지정한다. 후보마다 배치 또는 동시성 중 하나를 고정하고 새 구매자 구간을 할당한다. 아래 명령은 동시성 8·배치 10으로 이미 설정한 후보의 50·100 API 5회 측정 예시다.

```powershell
python scripts/burst-emoji-item/run-load-comparison.py --mode cost-optimizer --rates 50 100 --samples 5 `
  --api "$env:COST_OPTIMIZER_ORDER_API_BASE_URL" --read-api "$env:ORDER_READ_API_BASE_URL" `
  --actors scripts/mock-data/actors-dev.json --actor-offset 0 `
  --fifo-mapping "$env:ORDER_FIFO_MAPPING_UUID" --fifo-concurrency 8 --fifo-batch-size 10 `
  --output-directory "$env:USERPROFILE/Documents/memeowhub-order-benchmarks"
```

`--fifo-mapping`은 CloudWatch 수집을 포함한다. 부하 직전 활성 매핑과 기대값을 대조하고 메인 큐·연결된 DLQ의 잔량을 기록한다. 부하 직후 매핑·잔량을 다시 읽고 매핑 변경이나 조회 실패가 있으면 해당 표본을 집계에서 제외한다. 조회에는 기존 CloudFormation·CloudWatch·Lambda·DynamoDB 권한 외에 `lambda:GetEventSourceMapping`, `sqs:GetQueueUrl`, `sqs:GetQueueAttributes`가 필요하다.

공유 DynamoDB 테이블·GSI에는 60초 읽기·쓰기 소비량과 스로틀을, 프로비저닝 리소스에는 수집 시 용량 기준 최대 1분 사용률을 남긴다. FIFO는 활성 그룹·적체·메시지 삭제 속도와 Lambda 실제 동시성·지연을 함께 기록한다. 1분 집계에는 공유 트래픽이 포함될 수 있고 삭제량에는 중복 삭제가 포함될 수 있다. CloudWatch 반영 지연으로 데이터가 비면 `capture-metrics.py`로 새 파일에 다시 수집할 수 있다. 비용은 동일 조건에서 계량된 사용량과 청구 근거가 확보된 뒤 비교한다.

### 주문 장애 알림 연결

공통 플랫폼 스택 `infra/cfn/platform/slack-dlq-alerts.yml`에서 운영 Slack 채널을 등록하고
`SnsTopicArn` 출력을 사용한다. 주문 알람은 주문 스택에서 관리하므로 공통 스택의
`QueueName1`~`QueueName4`에는 주문 큐를 중복 등록하지 않는다.

General 주문, 별도 Burst 주문, 비용 최적화, Best Practice와 Blue/Green 라우터의
CloudFormation 파라미터 `OrderOperationsTopicArn`에 같은 ARN을 전달한다.
`scripts/deploy-order.ps1`, 전용 이모지 주문 배포 스크립트,
`deploy-blue-green.ps1 -Action DeployRouter`에서도 같은 이름의 옵션을 전달할 수 있다.
기존 CloudWatch 알람을 수동으로 만든 환경에서는 새 알람이 Slack으로 전달되는지 확인한 뒤
중복된 수동 알람만 정리한다.

```powershell
python scripts/burst-cost-optimizer-emoji-item/connect-order-dlq-slack.py --env dev --profile memeowhub-admin
```

HTTP API 5xx는 1분에 1건, DLQ는 1분에 조회 가능한 메시지 1건부터 감지한다.
원본 큐 지연은 기본 300초, 이벤트 소스 처리 실패는 분당 기본 3건 기준으로 2분 연속 평가한다.
각 임계값은 해당 템플릿 파라미터에서 조정한다. Outbox 스트림의 SQS 실패 목적지에는
처리 실패 호출의 메타데이터가 기록된다. 재처리는 원본 Outbox와 현재 업무 상태를 대조한 뒤 결정한다.
이모지 DLQ 대조 알림에는 메시지 ID와 대조 결과만 담긴다.


## 후속 인프라 최적화 단계의 100건 비교

1. 후속 비교 구성과 API가 준비되면 공용 `load-test.py`의 `--rate 100 --seconds 1`을 사용한다. 구성마다 서로 다른 구매자 100명과 같은 관측 조건으로 측정한다.
2. 발송률 미달, 최종 미확인·유실·실패 또는 남은 DLQ를 숨기지 않는다. 업무상 거부 대상은 정상 부하에서 제외하고 별도로 검증한다.
3. 입력률, 최종 완료 관측 시간, 성공 주문/초, 재시도 비용과 큐 잔량을 함께 기록한다.
4. 본체·GSI 소비량, 스로틀, Lambda 호출·실행 시간, SQS 재수신·적체를 수집한다. 리전별 단가와 청구 자료로 성공 주문당 비용 및 유휴·보관 비용을 계산한다.
5. 성공 후보끼리 시간·처리량·비용을 비교한다. 더 적은 비용에 더 오래 걸리는 후보는 그 사실을 기록한다. 허용 완료 시간이나 비용 가중치가 정해지지 않았다면 단일 최적값을 임의로 고르지 않는다.

CloudWatch는 60초 집계라 공유 트래픽이 섞일 수 있고 반영 지연도 있다. 지표 누락은 0이 아니다. Lambda Duration은 청구 Duration이 아니며 SQS 메시지 수는 과금 요청 수와 같지 않다. 수집 도구는 달러 총액을 추측하지 않는다. 로그·저장소·KMS 등을 포함한 과금 근거가 없으면 `minimumCostValidated=false`를 유지한다. 현재 **실제 100 RPS 성공과 최소 비용은 미검증**이다.

## 로컬 검증

```powershell
python -m unittest discover -s infra/cfn/order/tests -p 'test_cost_optimized*.py' -v
python -m unittest discover -s scripts/burst-cost-optimizer-emoji-item/tests -p 'test_*.py' -v
pwsh -NoProfile -File scripts/burst-cost-optimizer-emoji-item/tests/test-deployment.ps1
```

전용 템플릿의 리소스 보존·용량 전환, S3 대형 템플릿 경로, 사전 확인, 상태 대기, 구매자 분리, 동일 키 재시도 및 주문 검증을 검사한다. 실제 AWS 배포·성능·과금 검증과 구분한다.
