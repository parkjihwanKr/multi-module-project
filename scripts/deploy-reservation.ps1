Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(Get-Date -Format 'yyyyMMddHHmmss')"
$artifactKey = "snapshots/lambda/lambda-reservation-event/$scope/lambda-reservation-event.jar"
$jar = Join-Path $PWD "reservation\adapters\lambda-event\build\libs\lambda-event-0.0.1-SNAPSHOT-all.jar"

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
    InventoryTableName="memeowhub-inventories-$deployEnv" `
    ReservationTableName="memeowhub-reservations-$deployEnv" `
    ReservationOutboxTableName="memeowhub-reservations-outbox-$deployEnv" `
    Runtime="java17"

if ($LASTEXITCODE -ne 0) { throw "Reservation CloudFormation 배포에 실패했습니다." }
