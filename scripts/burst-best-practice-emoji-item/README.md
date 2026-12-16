# Best Practice 이모지 아이템 주문 배포 및 테스트

Best Practice는 별도 HTTP API, FIFO 큐와 DLQ, 접수·재시도 테이블, Lambda를 배포한다. 배포 스크립트는 기존 공유 스택의 Orders·Order Outbox·Catalog·Session과 Payment·소유권 테이블의 과금 모드를 확인하고, 필요한 스택을 온디맨드로 전환한 뒤 Best Practice를 배포한다. 기존 User 스택의 Session Authorizer를 사용한다.

이모지 주문 결제에는 기존 General `ConfirmPaymentHandlerV2`를 사용합니다. 배포는 공유 Payment 스택의 Payments, Payment Outbox, Payment Retry와 소유권 테이블 및 GSI를 온디맨드로 전환합니다. Outbox 스트림 배치와 상한이 있는 SQS 소비자 동시성은 기본 최소 10을 목표로 합니다. `-PaymentConsumerMaxConcurrency`로 소비자 목표를 조정할 수 있습니다. Payment Outbox 소비자가 구매자의 소유권을 부여하며, 소유권 API는 기존 테이블을 조회합니다. `-PaymentStackName`과 `-EntitlementStackName`으로 공유 스택 이름을 지정할 수 있습니다. 공유 구매 설정 변경 시 Python과 PyYAML을 사용합니다. 완료된 배포의 Payment·소유권 변경까지 복원하려면 `-RestoreJournalPath`를 지정하세요.

## 배포

백엔드 저장소 루트에서 아래 명령으로 `.ps1` 파일을 호출한다. 파일 실행 시 `$PSScriptRoot`는 스크립트 디렉터리다. 본문을 콘솔에 붙여 넣으면 값이 비어 있으므로, 진입점은 이 작업공간의 Best Practice 스크립트 디렉터리를 대체 경로로 사용한다. 기존 로컬 배포용 IAM 사용자를 쓰는 경우 `infra/cfn/gitaction/cfn.yml`의 Best Practice 배포 그룹과 멤버십을 먼저 반영한다.

```powershell
.\scripts\burst-best-practice-emoji-item\deploy-order.ps1 -DeployEnv dev `
  -AllowedOrigin 'https://your-frontend.example' -CheckOnly
```

`-CheckOnly`는 현재 모드와 전환 계획을 표시한다. 실제 실행에서 계획을 승인하면 필요한 공유 스택에 변경 세트를 적용하고, 공유 테이블의 온디맨드 상태를 재확인한 뒤 Lambda 빌드·테스트, 산출물 업로드, Best Practice 변경 세트 적용을 진행한다. 후속 단계가 실패하면 같은 실행에서 변경한 기존 스택을 역순으로 복원한다. 기본 대상은 `memeowhub-order-best-practice-dev`다. 기존 Best Practice 스택을 갱신할 때는 `-UpdateExisting`을 지정한다. 기본 소비 매핑은 동시성 32, 배치 10이며 `-ConsumerMaxConcurrency`와 `-ConsumerBatchSize`로 후보를 적용한다. 스택 출력의 `OrderApiBaseUrl`은 접수·상태 조회에, `ConsumerMappingUuid`는 FIFO 매핑 검증에 사용한다. 주문 상세 GET은 기존 Order API를 사용한다.

## 1~8번 최적화의 배포 반영

공유 테이블의 CloudFormation 템플릿이 이미 온디맨드여도 실제 테이블이 프로비저닝으로 바뀌어 있으면 일반 변경 세트는 변경 없음으로 끝날 수 있다. Best Practice 배포는 CloudFormation 처리 뒤 실제 과금 모드를 다시 확인한다. 불일치가 남은 배포 대상 테이블만 DynamoDB에서 온디맨드로 전환하며, 이전 테이블·GSI 용량을 복원 저널에 포함한다. 배포 계정에는 대상 테이블의 `dynamodb:UpdateTable` 권한이 필요하다.

Best Practice는 fat JAR 대신 접수·소비 `lib/` ZIP 2개와 `java/lib/` AWS SDK Layer ZIP 1개를 빌드·업로드한다. 다섯 Lambda가 같은 SDK Layer를 사용하며, 업로드 후 S3 바이트를 로컬 파일과 대조한다. General의 Layer와는 독립된 Best Practice 스택 소유의 Layer다. Cost Optimizer의 기존 fat JAR 배포 경로는 유지한다.

| 항목 | 반영 내용 |
| --- | --- |
| 1. 메모리 | 접수·소비·발행 복구·DLQ 대조 기본 2,048 MB, 상태 조회 기본 1,536 MB. `-LambdaMemorySize`와 `-QueryLambdaMemorySize`로 각각 조정한다. dev에서 기존과 같은 조건으로 비교하려면 `-LambdaMemorySize 1536`을 지정한다. |
| 2. 경량화 | 공통 Gradle의 Apache·Netty·Enhanced 제외 규칙과 기존 미사용 Wiring 제거가 반영된 런타임 의존성으로 ZIP을 생성한다. |
| 3. 초기화 | 기존 Mapper·Validator 재사용과 Mapper 초기화 계측이 들어간 핸들러·Wiring을 패키징한다. 계측 비중은 전후 개선율과 구분한다. |
| 4. 시작 작업 분리 | 기존 Cost Optimizer의 접수·상태 조회 분리 Wiring과 핸들러를 그대로 배포한다. |
| 5. 연결 재사용 | 기존 DynamoDB·SQS 클라이언트 재사용을 유지한다. 신규 변경은 없다. |
| 6. 시작 지연 | 게시 버전·`live` 별칭의 SnapStart를 유지한다. Provisioned Concurrency는 추가하지 않는다. |
| 7. 공통 의존성 | 루트 SDK BOM을 따르고, 두 어댑터가 사용하는 AWS SDK JAR의 합집합을 전용 Layer 하나에 넣는다. |
| 8. 패키징 | 함수 ZIP에는 핸들러와 SDK 외 의존성을 넣고, SDK JAR은 Layer에만 넣는다. Layer 변경도 게시 버전 설명에 포함한다. |

로컬 배포 IAM 사용자에게는 `infra/cfn/gitaction/cfn.yml`의 Best Practice SDK Layer 게시·조회·삭제 권한도 필요하다. 템플릿과 배포 코드 수정은 기존 AWS 스택을 자동으로 갱신하지 않는다. 실제 반영은 배포 후 `SdkLayerVersionArn`, 각 함수의 메모리와 `live` 버전을 확인한다. Layer 버전은 이전 함수 버전으로 복원할 수 있도록 보존하므로, 더 이상 사용하지 않는 버전은 별도로 정리한다.

## 배포 직후 복원

배포 직후 이전 상태로 복원할 수 있도록 배포 시 `-RestoreJournalPath`를 지정한다. 저널에는 이전 템플릿과 변경 파라미터가 포함되므로 로컬에 보관한다. 복원은 라우터 설정이나 주문 테스트 전에 실행한다.

```powershell
$journal = Join-Path $env:TEMP "best-practice-order-restore-$([guid]::NewGuid()).json"
.\scripts\burst-best-practice-emoji-item\deploy-order.ps1 -DeployEnv dev `
  -AllowedOrigin 'https://memeowhub.com' -RestoreJournalPath $journal
.\scripts\burst-best-practice-emoji-item\restore-order.ps1 -RestoreJournalPath $journal -CheckOnly
.\scripts\burst-best-practice-emoji-item\restore-order.ps1 -RestoreJournalPath $journal
```

최초 배포는 생성된 Best Practice 스택을 제거하고, 갱신 배포는 기존 Best Practice 설정을 복원한다. 두 경우 모두 해당 실행에서 변경된 공유 스택을 역순으로 복원한다. CloudFormation에서 보존하도록 지정된 테이블과 큐는 남는다.

### 부하 테스트 후 General dev 용량 복원

Best Practice URL을 사용하는 부하 실행기와 클라이언트를 중지한 뒤 실행한다. 이 스크립트는 복원 저널 없이도 현재 dev 스택 템플릿의 과금 모드 파라미터로 Orders, Order Outbox, Commerce Catalog, Session 및 GSI를 `PROVISIONED 1/1`로 복원한다. 변경 계획을 확인하고 `Y`를 입력해야 적용한다.

```powershell
.\scripts\burst-best-practice-emoji-item\restore-general.ps1 -CheckOnly
.\scripts\burst-best-practice-emoji-item\restore-general.ps1
```

기본 실행은 Best Practice 전용 스택을 보존한다. 전용 API까지 제거하려면 `-RemoveBestPracticeStack`을 추가한다. 이 옵션은 접수·재시도 테이블을 조회할 `dynamodb:Scan` 권한이 필요하며, 미처리 요청이 있으면 중단한다. 삭제 대상은 전용 스택이고, 템플릿에 `Retain`으로 지정된 큐·테이블·Layer 버전은 보존된다. 블루그린 라우터가 있는 배포는 아래 블루그린 복원 절차를 사용한다.

## 부하 테스트

```powershell
python scripts/burst-emoji-item/run-load-comparison.py --mode best-practice --preview
python scripts/burst-best-practice-emoji-item/run-sustained-load.py --preview
python scripts/burst-best-practice-emoji-item/run-sustained-load.py --seconds 10 --preview
```

기본 비교는 1·10·50·100·200건을 각 1회 실행하며, 200건은 100 RPS로 2초간 발송한다. 전용 지속 부하는 기본 5초 동안 500건을 발송하고, `--seconds 10`을 지정하면 10초 동안 1,000건을 발송한다. 두 경우 모두 각 초에 실제로 100건씩 시작됐는지와 최초 POST부터 300초 안에 유효한 HTTP 202 및 주문 행이 전건 확인됐는지를 판정한다.

```powershell
python scripts/burst-best-practice-emoji-item/run-sustained-load.py `
  --seconds 10 `
  --api $env:BEST_PRACTICE_ORDER_API_BASE_URL `
  --read-api $env:ORDER_READ_API_BASE_URL `
  --actors $actorsPath `
  --item $emojiItemId --unit-price $emojiUnitPrice `
  --output-directory "$env:USERPROFILE/Documents/memeowhub-order-benchmarks" `
  --capture-metrics
```

기본 비교는 고유 구매자 361명, 지속 부하는 각각 500명 또는 1,000명이 필요하다. 위 명령의 `$actorsPath`에는 등록된 1,000명의 세션 JSON 경로를 지정하고, `$emojiItemId`와 `$emojiUnitPrice`에는 카탈로그의 `sourceId`와 `price`를 지정한다. 기존 회차의 구매자를 다시 사용할 때는 다른 테스트 아이템을 지정할 수 있다. 배포 스택 이름을 바꿨다면 `--metric-stacks`에 전용 및 공유 스택을 지정한다.

### v3 사용자에 새 세션 등록

dev DynamoDB에 v3 테스트 사용자가 남아 있고 만료된 세션 행을 삭제했다면, 저장소 루트에서 다음 명령을 실행한다.

```powershell
python scripts/burst-cost-optimizer-emoji-item/mock-buyers.py refresh-mock-sessions --suffix v3 --refreshed-suffix v3-refresh
```

v3의 500개 사용자 ID를 재사용하고 새 쿠키에 대응하는 세션 행만 삽입한다. 실제 로그인 사용자와 기존 세션 행은 보존한다. 중간에 멈추면 같은 명령으로 이어서 등록할 수 있다. 예를 들어 361번까지 확인했다면 기존 suffix를 유지하고 `--start-at 362`를 추가한다. 이 경우 `Sessions ready: 139/139`는 362~500번 결과다. 등록을 마치면 General과 Best Practice 실행 명령에 `--actors scripts/mock-data/actors-dev-v3-refresh.json`을 지정한다.

## Blue-Green order and payment rollout

The rollout uses elapsed time from its own routing state. Update the Best Practice deploy IAM group in
`infra/cfn/gitaction/cfn.yml` for queue drain and payment verification. Use an existing General Order, Payment,
Emoji Item Entitlement, Catalog, Session and User stack. For frontend checkout, set
`VITE_BLUE_GREEN_ORDER_API_BASE_URL` to the router's `OrderApiBaseUrl` in the test frontend build.
A single emoji or meme emoji checkout without a time-sale promotion then uses the same stage URL for
`POST /burst/prepare` and its queue status lookup. It confirms payment through the shared
`POST /v2/payments/confirm` endpoint, which grants ownership through the Payment Outbox.
The frontend origin must match `-AllowedOrigin`.

```powershell
$blueGreen = '.\scripts\burst-best-practice-emoji-item\deploy-blue-green.ps1'
$origin = 'https://your-frontend.example'

& $blueGreen -Action DeployRouter -AllowedOrigin $origin -CheckOnly
$router = & $blueGreen -Action DeployRouter -AllowedOrigin $origin
$env:VITE_BLUE_GREEN_ORDER_API_BASE_URL = $router.OrderApiBaseUrl

& $blueGreen -Action Prepare
& $blueGreen -Action Status  # EarliestNextTransitionAt
# At or after EarliestNextTransitionAt:
& $blueGreen -Action Promote

# Run the order and payment load against the Blue-Green checkout.
& $blueGreen -Action Rollback
& $blueGreen -Action Status  # EarliestNextTransitionAt
# At or after EarliestNextTransitionAt, when Green work has drained:
& $blueGreen -Action Finalize -CheckOnly
& $blueGreen -Action Finalize
```

| Action | New orders | Existing orders and infrastructure |
| --- | --- | --- |
| DeployRouter | General | Deploys or updates Best Practice and increases shared capacity. Saves the restore journal. |
| Prepare | General | Both backends are available. Promote is gated for 15 minutes. |
| Promote | Best Practice | Status and retries use the backend selected at intake. |
| Rollback | General | Green keeps processing accepted orders. Finalize is gated for 15 minutes. |
| Finalize | General | Verifies Green queues, receipts, payment retries and ownership Outbox completion, then restores shared stacks from the journal. |

Each coexistence window starts when its phase is written and lasts at least 15 minutes.
Keep the same restore journal on the machine running the cycle, or pass
`-RestoreJournalPath` on each invocation. Finalize archives it and keeps the Best Practice stack
and request routing records for historical status. If a Green checkout is still waiting for approval,
finish or close that order before retrying Finalize.
