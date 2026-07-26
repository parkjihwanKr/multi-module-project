Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(Get-Date -Format 'yyyyMMddHHmmss')"

$httpArtifactKey = "snapshots/lambda/lambda-payment-adapters/$scope/lambda-payment-adapters.jar"
$eventArtifactKey = "snapshots/lambda/lambda-payment-event/$scope/lambda-payment-event.jar"

if ([string]::IsNullOrWhiteSpace($env:TOSS_SECRET_KEY)) {
  throw "TOSS_SECRET_KEY 환경 변수를 설정해야 합니다."
}

# settings.gradle 프로젝트 경로를 사용한다.
& .\gradlew.bat `
  :payment:adapters:lambda-payment-adapters:shadowJar `
  :payment:adapters:lambda-payment-event:shadowJar `
  -x test -x javadoc --no-daemon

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
    MemorySize="2048" `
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
    TossSecretKey=$env:TOSS_SECRET_KEY

if ($LASTEXITCODE -ne 0) {
  throw "Payment CloudFormation 배포에 실패했습니다."
}

aws cloudformation describe-stacks `
  --stack-name "memeowhub-payment-$deployEnv" `
  --region $region `
  --query "Stacks[0].Outputs" `
  --output table
