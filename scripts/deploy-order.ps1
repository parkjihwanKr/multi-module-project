param(
  [switch]$ForceRebuild
)

# 0) 공통 환경
Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"

# 미커밋 수정도 Lambda 코드 변경으로 인식되도록 매 배포마다 새 S3 경로를 사용한다.
# Git SHA만 사용하면 같은 커밋에서 재배포할 때 CloudFormation이 기존 Code 키를 유지할 수 있다.
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$scope = "manual/$(git rev-parse --short HEAD)/$deploymentNonce"

$artifactKey = "snapshots/lambda/order-adapters-lambda/$scope/order-adapters-lambda.jar"
$prepareArtifactKey = "snapshots/lambda/lambda-order-prepare/$scope/lambda-order-prepare.jar"
$createArtifactKey = "snapshots/lambda/lambda-order-create/$scope/lambda-order-create.jar"
$queryArtifactKey = "snapshots/lambda/lambda-order-query/$scope/lambda-order-query.jar"
$cancelArtifactKey = "snapshots/lambda/lambda-order-cancel/$scope/lambda-order-cancel.jar"
$refundArtifactKey = "snapshots/lambda/lambda-order-refund/$scope/lambda-order-refund.jar"
$streamEventArtifactKey = "snapshots/lambda/lambda-order-stream-event/$scope/lambda-order-stream-event.jar"
$consumerEventArtifactKey = "snapshots/lambda/lambda-order-consumer-event/$scope/lambda-order-consumer-event.jar"

$userStackName = "memeowhub-user-$deployEnv"

if ([string]::IsNullOrWhiteSpace($env:TOSS_SECRET_KEY)) {
  throw "TOSS_SECRET_KEY 환경 변수를 설정해야 합니다."
}

# 1) 공용 세션 Authorizer 출력값 조회 및 검증
$sessionAuthorizerArn = aws cloudformation describe-stacks `
  --stack-name $userStackName `
  --region $region `
  --query "Stacks[0].Outputs[?OutputKey=='SessionAuthorizerArn'].OutputValue | [0]" `
  --output text

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($sessionAuthorizerArn) -or $sessionAuthorizerArn -eq "None") {
  throw "SessionAuthorizerArn을 조회하지 못했습니다."
}

# 2) Lambda fatJar 빌드 — 4개씩 두 묶음
# 주의: settings.gradle의 실제 Gradle 프로젝트 별칭을 사용해야 합니다.
$shadowJarTasks = @(
  ":order:adapters:lambda-order-adapters:shadowJar",
  ":order:adapters:lambda-order-prepare:shadowJar",
  ":order:adapters:lambda-order-create:shadowJar",
  ":order:adapters:lambda-order-query:shadowJar",
  ":order:adapters:lambda-order-cancel:shadowJar",
  ":order:adapters:lambda-order-refund:shadowJar",
  ":order:adapters:lambda-order-stream-event:shadowJar",
  ":order:adapters:lambda-order-consumer-event:shadowJar"
)

# Gradle의 입력 변경 감지와 로컬 build/configuration cache를 사용해 변경된 Lambda만 다시 만든다.
# 의존성/빌드 캐시 이상을 배제해야 할 때만 .\scripts\deploy-order.ps1 -ForceRebuild 를 사용한다.
$gradleArgs = @(
  "--parallel",
  "--max-workers=4",
  "--build-cache",
  "--configuration-cache",
  "--configuration-cache-problems=warn"
)
if ($ForceRebuild) {
  $gradleArgs += "--rerun-tasks"
}

$shadowJarTaskGroups = @(
  $shadowJarTasks[0..3],
  $shadowJarTasks[4..7]
)

foreach ($shadowJarTaskGroup in $shadowJarTaskGroups) {
  & .\gradlew.bat @shadowJarTaskGroup @gradleArgs
  if ($LASTEXITCODE -ne 0) {
    throw "Order Lambda shadowJar 빌드에 실패했습니다."
  }
}

# 3) 정확한 fatJar 경로 지정
$artifactFiles = @(
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda\build\libs\lambda-order-adapters-0.0.1-SNAPSHOT-all.jar")
    Key = $artifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-prepare\build\libs\lambda-order-prepare-0.0.1-SNAPSHOT-all.jar")
    Key = $prepareArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-create\build\libs\lambda-order-create-0.0.1-SNAPSHOT-all.jar")
    Key = $createArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-query\build\libs\lambda-order-query-0.0.1-SNAPSHOT-all.jar")
    Key = $queryArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-cancel\build\libs\lambda-order-cancel-0.0.1-SNAPSHOT-all.jar")
    Key = $cancelArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-refund\build\libs\lambda-order-refund-0.0.1-SNAPSHOT-all.jar")
    Key = $refundArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-stream-event\build\libs\lambda-order-stream-event-0.0.1-SNAPSHOT-all.jar")
    Key = $streamEventArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "order\adapters\lambda-consumer-event\build\libs\lambda-order-consumer-event-0.0.1-SNAPSHOT-all.jar")
    Key = $consumerEventArtifactKey
  }
)

foreach ($artifact in $artifactFiles) {
  if (!(Test-Path -LiteralPath $artifact.Jar)) {
    throw "fatJar를 찾을 수 없습니다: $($artifact.Jar)"
  }
}

# 4) Artifact 업로드 및 검증 — 4개씩
$uploadGroups = @(
  $artifactFiles[0..3],
  $artifactFiles[4..7]
)

foreach ($uploadGroup in $uploadGroups) {
  foreach ($artifact in $uploadGroup) {
    Write-Host "업로드: $($artifact.Jar)"
    Write-Host "대상: s3://$artifactBucket/$($artifact.Key)"

    aws s3 cp $artifact.Jar "s3://$artifactBucket/$($artifact.Key)" `
      --region $region

    if ($LASTEXITCODE -ne 0) {
      throw "Order artifact 업로드에 실패했습니다: $($artifact.Key)"
    }

    aws s3api head-object `
      --bucket $artifactBucket `
      --key $artifact.Key `
      --region $region `
      --query "{Key:Key,Size:ContentLength,LastModified:LastModified,ETag:ETag}" `
      --output table

    if ($LASTEXITCODE -ne 0) {
      throw "Order artifact 업로드 검증에 실패했습니다: $($artifact.Key)"
    }
  }
}

# 5) CloudFormation 템플릿 검증
aws cloudformation validate-template `
  --template-body "file://infra/cfn/order/order.yml" `
  --region $region | Out-Null

if ($LASTEXITCODE -ne 0) {
  throw "Order CloudFormation 템플릿 검증에 실패했습니다."
}

# 6) Order 인프라 배포
aws cloudformation deploy `
  --stack-name "memeowhub-order-$deployEnv" `
  --template-file "infra/cfn/order/order.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    PrepareArtifactKey=$prepareArtifactKey `
    CreateArtifactKey=$createArtifactKey `
    QueryArtifactKey=$queryArtifactKey `
    CancelArtifactKey=$cancelArtifactKey `
    RefundArtifactKey=$refundArtifactKey `
    StreamEventArtifactKey=$streamEventArtifactKey `
    ConsumerEventArtifactKey=$consumerEventArtifactKey `
    Runtime="java17" `
    MemorySize="1536" `
    Timeout="30" `
    ApiName="api-order" `
    OrdersTableName="memeowhub-orders-$deployEnv" `
    OrderOutboxTableName="memeowhub-orders-outbox-$deployEnv" `
    PaymentTableName="memeowhub-payments-$deployEnv" `
    PaymentOutboxTableName="memeowhub-payments-outbox-$deployEnv" `
    ProductTableName="memeowhub-products-$deployEnv" `
    CommerceCatalogTableName="memeowhub-commerce-catalog-dev" `
    InventoryTableName="memeowhub-inventories-$deployEnv" `
    ReservationTableName="memeowhub-reservations-$deployEnv" `
    CartTableName="memeowhub-carts-$deployEnv" `
    InventoryOutboxTableName="memeowhub-inventory-outbox-$deployEnv" `
    ReservationOutboxTableName="memeowhub-reservations-outbox-$deployEnv" `
    EmojiItemEntitlementTableName="memeowhub-emoji-item-entitlements-$deployEnv" `
    TossBaseUrl="https://api.tosspayments.com" `
    SessionAuthorizerArn=$sessionAuthorizerArn `
    TossSecretKey=$env:TOSS_SECRET_KEY

if ($LASTEXITCODE -ne 0) {
  throw "Order CloudFormation 배포에 실패했습니다."
}

# 7) 배포 결과 확인
aws cloudformation describe-stacks `
  --stack-name "memeowhub-order-$deployEnv" `
  --region $region `
  --query "Stacks[0].Outputs" `
  --output table
