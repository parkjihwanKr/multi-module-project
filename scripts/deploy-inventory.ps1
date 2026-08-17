# 0) 공통 환경 변수 선언
$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"

$streamEventJar = "inventory\adapters\lambda-stream-event\build\libs\lambda-stream-event-0.0.1-SNAPSHOT-all.jar"
$consumerEventJar = "inventory\adapters\lambda-consumer-event\build\libs\lambda-consumer-event-0.0.1-SNAPSHOT-all.jar"

$streamEventKey = "snapshots/lambda/lambda-inventory-stream-event/$scope/lambda-inventory-stream-event.jar"
$consumerEventKey = "snapshots/lambda/lambda-inventory-consumer-event/$scope/lambda-inventory-consumer-event.jar"

# 1) Inventory shadowJar build
& .\gradlew.bat `
  :inventory:adapters:lambda-stream-event:shadowJar `
  :inventory:adapters:lambda-consumer-event:shadowJar `
  -x test `
  -x javadoc `
  --no-daemon

if ($LASTEXITCODE -ne 0) {
  throw "Inventory Lambda shadow JAR 빌드 실패"
}

if (-not (Test-Path $streamEventJar)) {
  throw "stream-event JAR를 찾을 수 없습니다: $streamEventJar"
}

if (-not (Test-Path $consumerEventJar)) {
  throw "consumer-event JAR를 찾을 수 없습니다: $consumerEventJar"
}

# 2) shadowJar S3 업로드
aws s3 cp `
  $streamEventJar `
  "s3://$artifactBucket/$streamEventKey" `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "Inventory stream-event JAR 업로드 실패"
}

aws s3 cp `
  $consumerEventJar `
  "s3://$artifactBucket/$consumerEventKey" `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "Inventory consumer-event JAR 업로드 실패"
}

aws s3api head-object `
  --bucket $artifactBucket `
  --key $streamEventKey `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "업로드된 stream-event artifact 확인 실패"
}

aws s3api head-object `
  --bucket $artifactBucket `
  --key $consumerEventKey `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "업로드된 consumer-event artifact 확인 실패"
}

# 3) CloudFormation 검증 및 배포
aws cloudformation validate-template `
  --template-body "file://infra/cfn/inventory/inventory.yml" `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "Inventory CloudFormation 템플릿 검증 실패"
}

aws cloudformation deploy `
  --stack-name "memeowhub-inventory-$deployEnv" `
  --template-file "infra/cfn/inventory/inventory.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    StreamEventArtifactKey=$streamEventKey `
    ConsumerEventArtifactKey=$consumerEventKey

if ($LASTEXITCODE -ne 0) {
  throw "Inventory CloudFormation 배포 실패"
}