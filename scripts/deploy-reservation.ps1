# 0) 환경 변수 설정
Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$artifactKey = "snapshots/lambda/lambda-reservation-event/$scope/lambda-reservation-event.jar"
$jar = Join-Path $PWD "reservation\adapters\lambda-event\build\libs\lambda-event-0.0.1-SNAPSHOT-all.jar"
$inventoryStackName = "memeowhub-inventory-$deployEnv"

# 1) CFN stack에서 환경 변수 추출
$inventoryOutboxQueueUrl = aws cloudformation list-exports --region $region --query "Exports[?Name=='$inventoryStackName-InventoryOutboxQueueUrl'].Value | [0]" --output text
$inventoryOutboxQueueArn = aws cloudformation list-exports --region $region --query "Exports[?Name=='$inventoryStackName-InventoryOutboxQueueArn'].Value | [0]" --output text

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($inventoryOutboxQueueUrl) -or $inventoryOutboxQueueUrl -eq "None") {
  throw "Inventory outbox queue URL export를 찾을 수 없습니다. Inventory stack을 먼저 배포하세요."
}
if ([string]::IsNullOrWhiteSpace($inventoryOutboxQueueArn) -or $inventoryOutboxQueueArn -eq "None") {
  throw "Inventory outbox queue ARN export를 찾을 수 없습니다. Inventory stack을 먼저 배포하세요."
}

& .\gradlew.bat :reservation:adapters:lambda-event:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Reservation event Lambda 빌드에 실패했습니다." }
if (!(Test-Path -LiteralPath $jar)) { throw "fatJar를 찾을 수 없습니다: $jar" }

aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Reservation event artifact 업로드에 실패했습니다." }

aws cloudformation deploy `
  --stack-name "memeowhub-reservation-$deployEnv" `
  --template-file "infra/cfn/reservation/reservation.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    EventArtifactKey=$artifactKey `
    InventoryOutboxQueueUrl=$inventoryOutboxQueueUrl `
    InventoryOutboxQueueArn=$inventoryOutboxQueueArn `
    ReservationTableName="memeowhub-reservations-$deployEnv" `
    ReservationOutboxTableName="memeowhub-reservations-outbox-$deployEnv" `
    Runtime="java17"

if ($LASTEXITCODE -ne 0) { throw "Reservation CloudFormation 배포에 실패했습니다." }
