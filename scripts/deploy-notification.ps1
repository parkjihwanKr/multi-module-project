param(
  [switch]$ForceRebuild,
  [ValidateSet("dev", "prod")]
  [string]$DeployEnv = "dev",
  [string]$Profile = "",
  [string]$ApiCustomDomainName = "api.prod.memeowhub.com",
  [ValidateSet("true", "false")]
  [string]$CreateCustomDomainMapping = "true"
)

Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"

$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$scope = "manual/$(git rev-parse --short HEAD)/$deploymentNonce"
$awsProfileArgs = if ([string]::IsNullOrWhiteSpace($Profile)) { @() } else { @("--profile", $Profile) }

$httpArtifactKey = "snapshots/lambda/lambda-notification-adapters/$scope/lambda-notification-adapters.jar"
$streamEventArtifactKey = "snapshots/lambda/lambda-notification-stream-event/$scope/lambda-notification-stream-event.jar"
$consumerEventArtifactKey = "snapshots/lambda/lambda-notification-consumer-event/$scope/lambda-notification-consumer-event.jar"
$notificationOutboxTableName = "memeowhub-notifications-outbox"
$userStackName = "memeowhub-user-$DeployEnv"

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) {
    throw $message
  }
}

function Get-StackOutput([string]$StackName, [string]$OutputKey) {
  $value = aws @awsProfileArgs cloudformation describe-stacks `
    --stack-name $StackName `
    --region $region `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text

  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "$StackName 스택에서 $OutputKey 출력을 조회하지 못했습니다."
  }
  return $value.Trim()
}

$sessionAuthorizerArn = Get-StackOutput $userStackName "SessionAuthorizerArn"

$shadowJarTasks = @(
  ":notification:adapters:lambda-notification-adapters:shadowJar",
  ":notification:adapters:lambda-notification-stream-event:shadowJar",
  ":notification:adapters:lambda-notification-consumer-event:shadowJar"
)
$gradleArgs = @("--parallel", "--max-workers=3", "--build-cache", "--configuration-cache", "--configuration-cache-problems=warn")
if ($ForceRebuild) {
  $gradleArgs += "--rerun-tasks"
}

& .\gradlew.bat @shadowJarTasks @gradleArgs
Assert-LastExit "Notification Lambda shadowJar 빌드에 실패했습니다."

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

  aws @awsProfileArgs s3 cp $artifact.Jar "s3://$artifactBucket/$($artifact.Key)" --region $region
  if ($LASTEXITCODE -ne 0) {
    throw "Notification artifact 업로드에 실패했습니다: $($artifact.Key)"
  }

  aws @awsProfileArgs s3api head-object `
    --bucket $artifactBucket `
    --key $artifact.Key `
    --region $region `
    --query "{Key:Key,Size:ContentLength,LastModified:LastModified,ETag:ETag}" `
    --output table
  if ($LASTEXITCODE -ne 0) {
    throw "Notification artifact 업로드 검증에 실패했습니다: $($artifact.Key)"
  }
}

aws @awsProfileArgs cloudformation validate-template `
  --template-body "file://infra/cfn/notification/notification.yml" `
  --region $region | Out-Null
if ($LASTEXITCODE -ne 0) {
  throw "Notification CloudFormation 템플릿 검증에 실패했습니다."
}

aws @awsProfileArgs cloudformation deploy `
  --stack-name "memeowhub-notification-$DeployEnv" `
  --template-file "infra/cfn/notification/notification.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$DeployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$httpArtifactKey `
    StreamEventArtifactKey=$streamEventArtifactKey `
    ConsumerEventArtifactKey=$consumerEventArtifactKey `
    Runtime="java17" `
    MemorySize="1536" `
    Timeout="30" `
    ApiName="api-notification" `
    ApiCustomDomainName=$ApiCustomDomainName `
    CreateCustomDomainMapping=$CreateCustomDomainMapping `
    SessionAuthorizerArn=$sessionAuthorizerArn

if ($LASTEXITCODE -ne 0) {
  throw "Notification CloudFormation 배포에 실패했습니다."
}

aws @awsProfileArgs dynamodb describe-table `
  --table-name $notificationOutboxTableName `
  --region $region `
  --query "Table.{Name:TableName,Status:TableStatus,StreamArn:LatestStreamArn}" `
  --output table
if ($LASTEXITCODE -ne 0) {
  throw "Notification outbox DynamoDB 테이블 생성 검증에 실패했습니다."
}

aws @awsProfileArgs cloudformation describe-stacks `
  --stack-name "memeowhub-notification-$DeployEnv" `
  --region $region `
  --query "Stacks[0].Outputs" `
  --output table
Assert-LastExit "Notification CloudFormation 출력 조회에 실패했습니다."
