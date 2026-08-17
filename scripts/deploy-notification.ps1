Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"

$httpArtifactKey = "snapshots/lambda/lambda-notification-adapters/$scope/lambda-notification-adapters.jar"
$streamEventArtifactKey = "snapshots/lambda/lambda-notification-stream-event/$scope/lambda-notification-stream-event.jar"
$consumerEventArtifactKey = "snapshots/lambda/lambda-notification-consumer-event/$scope/lambda-notification-consumer-event.jar"
$notificationOutboxTableName = "memeowhub-notifications-outbox"
$authStackName = "memeowhub-auth-$deployEnv"

$cognitoClientId = aws cloudformation describe-stacks `
  --stack-name $authStackName `
  --region $region `
  --query "Stacks[0].Outputs[?OutputKey=='UserPoolClientId'].OutputValue | [0]" `
  --output text

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($cognitoClientId) -or $cognitoClientId -eq "None") {
  throw "Cognito UserPoolClientId를 조회하지 못했습니다."
}

$cognitoUserPoolId = aws cloudformation describe-stacks `
  --stack-name $authStackName `
  --region $region `
  --query "Stacks[0].Outputs[?OutputKey=='UserPoolId'].OutputValue | [0]" `
  --output text

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($cognitoUserPoolId) -or $cognitoUserPoolId -eq "None") {
  throw "Cognito UserPoolId를 조회하지 못했습니다."
}

& .\gradlew.bat `
  :notification:adapters:lambda-notification-adapters:shadowJar `
  :notification:adapters:lambda-notification-stream-event:shadowJar `
  :notification:adapters:lambda-notification-consumer-event:shadowJar `
  -x test -x javadoc --no-daemon

if ($LASTEXITCODE -ne 0) {
  throw "Notification Lambda shadowJar 빌드에 실패했습니다."
}

$artifacts = @(
  @{
    Jar = (Join-Path $PWD "notification\adapters\lambda\build\libs\lambda-notification-adapters-0.0.1-SNAPSHOT-all.jar")
    Key = $httpArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "notification\adapters\lambda-stream-event\build\libs\lambda-notification-stream-event-0.0.1-SNAPSHOT-all.jar")
    Key = $streamEventArtifactKey
  },
  @{
    Jar = (Join-Path $PWD "notification\adapters\lambda-consumer-event\build\libs\lambda-notification-consumer-event-0.0.1-SNAPSHOT-all.jar")
    Key = $consumerEventArtifactKey
  }
)

foreach ($artifact in $artifacts) {
  if (!(Test-Path -LiteralPath $artifact.Jar)) {
    throw "fatJar를 찾을 수 없습니다: $($artifact.Jar)"
  }

  aws s3 cp $artifact.Jar "s3://$artifactBucket/$($artifact.Key)" --region $region
  if ($LASTEXITCODE -ne 0) {
    throw "Notification artifact 업로드에 실패했습니다: $($artifact.Key)"
  }

  aws s3api head-object `
    --bucket $artifactBucket `
    --key $artifact.Key `
    --region $region `
    --query "{Key:Key,Size:ContentLength,LastModified:LastModified,ETag:ETag}" `
    --output table
  if ($LASTEXITCODE -ne 0) {
    throw "Notification artifact 업로드 검증에 실패했습니다: $($artifact.Key)"
  }
}

aws cloudformation validate-template `
  --template-body "file://infra/cfn/notification/notification.yml" `
  --region $region | Out-Null
if ($LASTEXITCODE -ne 0) {
  throw "Notification CloudFormation 템플릿 검증에 실패했습니다."
}

aws cloudformation deploy `
  --stack-name "memeowhub-notification-$deployEnv" `
  --template-file "infra/cfn/notification/notification.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$httpArtifactKey `
    StreamEventArtifactKey=$streamEventArtifactKey `
    ConsumerEventArtifactKey=$consumerEventArtifactKey `
    Runtime="java17" `
    MemorySize="1536" `
    Timeout="30" `
    ApiName="api-notification" `
    CognitoClientId=$cognitoClientId `
    CognitoUserPoolId=$cognitoUserPoolId `
    CreateCustomDomainMapping="true" `
    ApiCustomDomainName="api.prod.memeowhub.com"

if ($LASTEXITCODE -ne 0) {
  throw "Notification CloudFormation 배포에 실패했습니다."
}

aws dynamodb describe-table `
  --table-name $notificationOutboxTableName `
  --region $region `
  --query "Table.{Name:TableName,Status:TableStatus,StreamArn:LatestStreamArn}" `
  --output table
if ($LASTEXITCODE -ne 0) {
  throw "Notification outbox DynamoDB 테이블 생성 검증에 실패했습니다."
}

aws cloudformation describe-stacks `
  --stack-name "memeowhub-notification-$deployEnv" `
  --region $region `
  --query "Stacks[0].Outputs" `
  --output table
