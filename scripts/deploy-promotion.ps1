param(
  [ValidateSet("dev", "prod")]
  [string]$DeployEnv = "dev",
  [switch]$ForceRebuild,
  [ValidateSet("true", "false")]
  [string]$CreateCustomDomainMapping = "true",
  [string]$ApiCustomDomainName = ""
)

Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$ErrorActionPreference = "Stop"
$env:AWS_CLI_FILE_ENCODING = "UTF-8"

$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$scope = "manual/$(git rev-parse --short HEAD)/$deploymentNonce"
$templatePath = Join-Path $env:TEMP "promotion-$DeployEnv-cfn.yml"
$approvePromotionFunctionName = "approve-promotion-adapters-$DeployEnv"
$processPromotionScheduleFunctionName = "process-promotion-schedule-adapters-$DeployEnv"
$manifestBootstrapOutputPath = Join-Path $env:TEMP "promotion-banner-manifest-$DeployEnv.json"

if ([string]::IsNullOrWhiteSpace($ApiCustomDomainName)) {
  # 현재 운영 도메인은 dev stage API를 직접 매핑해 사용한다.
  $ApiCustomDomainName = "api.prod.memeowhub.com"
}

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) {
    throw $message
  }
}

function Assert-ApiCustomDomainExists([string]$DomainName) {
  aws apigatewayv2 get-domain-name `
    --domain-name $DomainName `
    --region $region `
    --query "DomainName" `
    --output text | Out-Null

  if ($LASTEXITCODE -ne 0) {
    throw "API Gateway 사용자 지정 도메인을 찾을 수 없습니다: $DomainName"
  }
}

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks `
    --stack-name $StackName `
    --region $region `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text

  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

function Get-ShadowJar {
  param([string]$ModuleDirectory)

  $jar = Get-ChildItem "$ModuleDirectory\build\libs\*-all.jar" |
    Sort-Object LastWriteTimeUtc -Descending |
    Select-Object -First 1 -ExpandProperty FullName
  if ([string]::IsNullOrWhiteSpace($jar)) {
    throw "Promotion Lambda shadow JAR was not found: $ModuleDirectory"
  }
  return $jar
}

$sessionAuthorizerArn = Get-StackOutput "memeowhub-user-$DeployEnv" "SessionAuthorizerArn"
$usersTableName = Get-StackOutput "memeowhub-user-$DeployEnv" "UserTableName"
$ordersTableName = Get-StackOutput "memeowhub-order-$DeployEnv" "OrdersTableName"
$paymentTableName = Get-StackOutput "memeowhub-payment-$DeployEnv" "PaymentTableName"
$paymentOutboxTableName = Get-StackOutput "memeowhub-payment-$DeployEnv" "PaymentsOutboxTableName"
$commerceMetricTableName = Get-StackOutput "memeowhub-commerce-metric-$DeployEnv" "CommerceMetricTableName"
$notificationTableName = Get-StackOutput "memeowhub-notification-$DeployEnv" "NotificationTableName"
$notificationOutboxQueueUrl = Get-StackOutput "memeowhub-notification-$DeployEnv" "NotificationOutboxQueueUrl"
$publicBucketName = Get-StackOutput "memeowhub-file-$DeployEnv" "PublicBucketOutputName"

if ($CreateCustomDomainMapping -eq "true") {
  Write-Host "프로모션 API 사용자 지정 도메인: $ApiCustomDomainName"
  Assert-ApiCustomDomainExists $ApiCustomDomainName
}

$shadowJarTasks = @(
  ":promotion:adapters:lambda-promotion-adapters:shadowJar",
  ":promotion:adapters:lambda-promotion-register:shadowJar",
  ":promotion:adapters:lambda-promotion-query:shadowJar",
  ":promotion:adapters:lambda-promotion-performance:shadowJar",
  ":promotion:adapters:lambda-promotion-schedule:shadowJar",
  ":promotion:adapters:lambda-promotion-stream-event:shadowJar",
  ":promotion:adapters:lambda-promotion-consumer-event:shadowJar"
)
$gradleArgs = @("--parallel", "--max-workers=4", "--build-cache", "--configuration-cache")
if ($ForceRebuild) {
  $gradleArgs += "--rerun-tasks"
}

& .\gradlew.bat @shadowJarTasks @gradleArgs -x test -x javadoc
Assert-LastExit "Promotion Lambda shadow JAR build failed."

$artifacts = @(
  @{ Module = "promotion\adapters\lambda"; Key = "snapshots/lambda/lambda-promotion-adapters/$scope/lambda-promotion-adapters.jar"; Parameter = "ArtifactKey" },
  @{ Module = "promotion\adapters\lambda-register"; Key = "snapshots/lambda/lambda-promotion-register/$scope/lambda-promotion-register.jar"; Parameter = "RegisterArtifactKey" },
  @{ Module = "promotion\adapters\lambda-query"; Key = "snapshots/lambda/lambda-promotion-query/$scope/lambda-promotion-query.jar"; Parameter = "QueryArtifactKey" },
  @{ Module = "promotion\adapters\lambda-performance"; Key = "snapshots/lambda/lambda-promotion-performance/$scope/lambda-promotion-performance.jar"; Parameter = "PerformanceArtifactKey" },
  @{ Module = "promotion\adapters\lambda-schedule"; Key = "snapshots/lambda/lambda-promotion-schedule/$scope/lambda-promotion-schedule.jar"; Parameter = "ScheduleArtifactKey" },
  @{ Module = "promotion\adapters\lambda-stream-event"; Key = "snapshots/lambda/lambda-promotion-stream-event/$scope/lambda-promotion-stream-event.jar"; Parameter = "StreamEventArtifactKey" },
  @{ Module = "promotion\adapters\lambda-consumer-event"; Key = "snapshots/lambda/lambda-promotion-consumer-event/$scope/lambda-promotion-consumer-event.jar"; Parameter = "ConsumerEventArtifactKey" }
)

foreach ($artifact in $artifacts) {
  $artifact.Jar = Get-ShadowJar $artifact.Module
  aws s3 cp $artifact.Jar "s3://$artifactBucket/$($artifact.Key)" --region $region
  Assert-LastExit "Promotion artifact upload failed: $($artifact.Key)"

  aws s3api head-object --bucket $artifactBucket --key $artifact.Key --region $region | Out-Null
  Assert-LastExit "Promotion artifact verification failed: $($artifact.Key)"
}

# AWS CLI가 Windows 시스템 코드페이지와 무관하게 CloudFormation YAML을 읽도록 ASCII 임시본을 사용한다.
$templateBody = Get-Content -LiteralPath "infra/cfn/promotion/promotion.yml" -Raw
$templateBody = [regex]::Replace($templateBody, '[\u0085\u2028\u2029]', "`n")
$templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

# 51,200 bytes가 넘는 템플릿은 --template-body 검증이 불가능하다.
# 아래 cloudformation deploy가 S3 업로드 후 동일하게 템플릿을 검증한다.

$parameterOverrides = @(
  "ApiName=api-promotion",
  "DeployEnv=$DeployEnv",
  "DeploymentNonce=$deploymentNonce",
  "ArtifactBucket=$artifactBucket",
  "Runtime=java17",
  "MemorySize=1536",
  "Timeout=30",
  "PromotionTableName=memeowhub-promotions-$DeployEnv",
  "PromotionOutboxTableName=memeowhub-promotions-outbox-$DeployEnv",
  "DailyPromotionPerformanceTableName=memeowhub-daily-promotion-performances-$DeployEnv",
  "UsersTableName=$usersTableName",
  "ProductsTableName=memeowhub-products-$DeployEnv",
  "OrdersTableName=$ordersTableName",
  # RegisterPromotionApplicationService writes a PAYMENT_PENDING event to this existing shared table.
  "OrdersOutboxTableName=memeowhub-orders-outbox",
  "CommerceMetricTableName=$commerceMetricTableName",
  "PaymentTableName=$paymentTableName",
  "PaymentOutboxTableName=$paymentOutboxTableName",
  "NotificationTableName=$notificationTableName",
  "NotificationOutboxQueueUrl=$notificationOutboxQueueUrl",
  "PublicBucketName=$publicBucketName",
  "SessionAuthorizerArn=$sessionAuthorizerArn",
  "CorsAllowedOrigin=https://memeowhub.com",
  "ApiCustomDomainName=$ApiCustomDomainName",
  "CreateCustomDomainMapping=$CreateCustomDomainMapping"
)
foreach ($artifact in $artifacts) {
  $parameterOverrides += "$($artifact.Parameter)=$($artifact.Key)"
}
if (![string]::IsNullOrWhiteSpace($env:TOSS_SECRET_KEY)) {
  $parameterOverrides += "TossSecretKey=$env:TOSS_SECRET_KEY"
}

aws cloudformation deploy `
  --stack-name "memeowhub-promotion-$DeployEnv" `
  --template-file $templatePath `
  --s3-bucket $artifactBucket `
  --s3-prefix "cloudformation/promotion/$DeployEnv" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides $parameterOverrides
Assert-LastExit "Promotion CloudFormation deploy failed."

aws lambda get-function `
  --function-name $approvePromotionFunctionName `
  --region $region `
  --query "Configuration.FunctionName" `
  --output text | Out-Null
Assert-LastExit "Approve promotion Lambda deployment verification failed: $approvePromotionFunctionName"

# 배포 직후에도 다음 월요일까지 기다리지 않고 ACTIVE 메인 배너 manifest를 생성한다.
aws lambda invoke `
  --function-name $processPromotionScheduleFunctionName `
  --invocation-type RequestResponse `
  --cli-binary-format raw-in-base64-out `
  --payload '{"process":"DUE_PROMOTION_SCHEDULE"}' `
  --region $region `
  $manifestBootstrapOutputPath | Out-Null
Assert-LastExit "Promotion banner manifest bootstrap failed."
