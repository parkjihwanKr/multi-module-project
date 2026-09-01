param(
  [switch]$ForceRebuild
)

Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"
# Windows AWS CLI가 CloudFormation YAML을 시스템 코드페이지가 아닌 UTF-8로 읽도록 고정한다.
$env:AWS_CLI_FILE_ENCODING = "UTF-8"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)-$(Get-Date -Format 'yyyyMMddHHmmss')"

$httpArtifactKey = "snapshots/lambda/lambda-payment-adapters/$scope/lambda-payment-adapters.jar"
$eventArtifactKey = "snapshots/lambda/lambda-payment-event/$scope/lambda-payment-event.jar"
$authStackName = "memeowhub-user-$deployEnv"

$sessionAuthorizerArn = aws cloudformation describe-stacks `
  --stack-name $authStackName `
  --region $region `
  --query "Stacks[0].Outputs[?OutputKey=='SessionAuthorizerArn'].OutputValue | [0]" `
  --output text

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($sessionAuthorizerArn) -or $sessionAuthorizerArn -eq "None") {
  throw "SessionAuthorizerArn을 조회하지 못했습니다."
}

if ([string]::IsNullOrWhiteSpace($env:TOSS_SECRET_KEY)) {
  throw "TOSS_SECRET_KEY 환경 변수를 설정해야 합니다."
}

# Gradle의 입력 변경 감지와 로컬 build/configuration cache를 사용해 변경된 Lambda만 다시 만든다.
# 의존성/빌드 캐시 이상을 배제해야 할 때만 .\scripts\deploy-payment.ps1 -ForceRebuild 를 사용한다.
$shadowJarTasks = @(
  ":payment:adapters:lambda-payment-adapters:shadowJar",
  ":payment:adapters:lambda-payment-event:shadowJar"
)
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

& .\gradlew.bat @shadowJarTasks @gradleArgs

if ($LASTEXITCODE -ne 0) {
  throw "Payment Lambda shadowJar 빌드에 실패했습니다."
}

$artifacts = @(
  @{
    Jar = (Join-Path $PWD "payment\adapters\lambda\build\libs\lambda-payment-adapters-0.0.1-SNAPSHOT-all.jar")
    Key = $httpArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "payment\adapters\lambda-event\build\libs\lambda-payment-event-0.0.1-SNAPSHOT-all.jar")
    Key = $eventArtifactKey
  }
)

foreach ($artifact in $artifacts) {
  if (!(Test-Path -LiteralPath $artifact.Jar)) {
    throw "fatJar를 찾을 수 없습니다: $($artifact.Jar)"
  }

  $jarFile = Get-Item -LiteralPath $artifact.Jar
  $jarHash = (Get-FileHash -LiteralPath $artifact.Jar -Algorithm SHA256).Hash
  Write-Host "Uploading payment artifact: path=$($artifact.Jar), lastWriteTime=$($jarFile.LastWriteTime.ToString('o')), sha256=$jarHash"

  aws s3 cp $artifact.Jar "s3://$artifactBucket/$($artifact.Key)" --region $region
  if ($LASTEXITCODE -ne 0) {
    throw "Payment artifact 업로드에 실패했습니다: $($artifact.Key)"
  }

  aws s3api head-object `
    --bucket $artifactBucket `
    --key $artifact.Key `
    --region $region `
    --query "{Key:Key,Size:ContentLength,LastModified:LastModified,ETag:ETag}" `
    --output table
  if ($LASTEXITCODE -ne 0) {
    throw "Payment artifact 업로드 검증에 실패했습니다: $($artifact.Key)"
  }
}

aws cloudformation validate-template `
  --template-body "file://infra/cfn/payment/payment.yml" `
  --region $region | Out-Null
if ($LASTEXITCODE -ne 0) {
  throw "Payment CloudFormation 템플릿 검증에 실패했습니다."
}

aws cloudformation deploy `
  --stack-name "memeowhub-payment-$deployEnv" `
  --template-file "infra/cfn/payment/payment.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$httpArtifactKey `
    EventArtifactKey=$eventArtifactKey `
    Runtime="java17" `
    MemorySize="1536" `
    Timeout="30" `
    ApiName="api-payment" `
    PaymentTableName="memeowhub-payments-$deployEnv" `
    PaymentOutboxTableName="memeowhub-payments-outbox-$deployEnv" `
    OrderTableName="memeowhub-orders-$deployEnv" `
    OrderOutboxTableName="memeowhub-orders-outbox-$deployEnv" `
    ProductTableName="memeowhub-products-$deployEnv" `
    InventoryTableName="memeowhub-inventories-$deployEnv" `
    ReservationTableName="memeowhub-reservations-$deployEnv" `
    InventoryOutboxTableName="memeowhub-inventory-outbox-$deployEnv" `
    ReservationOutboxTableName="memeowhub-reservations-outbox-$deployEnv" `
    EmojiTableName="memeowhub-emojis-$deployEnv" `
    MemeEmojiTableName="memeowhub-meme-emojis-$deployEnv" `
    TossBaseUrl="https://api.tosspayments.com" `
    TossSecretKey=$env:TOSS_SECRET_KEY `
    SessionAuthorizerArn=$sessionAuthorizerArn

if ($LASTEXITCODE -ne 0) {
  throw "Payment CloudFormation 배포에 실패했습니다."
}

aws cloudformation describe-stacks `
  --stack-name "memeowhub-payment-$deployEnv" `
  --region $region `
  --query "Stacks[0].Outputs" `
  --output table
