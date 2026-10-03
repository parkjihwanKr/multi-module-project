Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

param(
  [ValidateSet("dev", "prod")]
  [string]$DeployEnv = "dev",
  [switch]$ForceRebuild,
  [string]$Region = "ap-northeast-2",
  [string]$ArtifactBucket = "maven-meme-commerce-apne2",
  [string]$CorsAllowedOrigin = "https://memeowhub.com",
  [string]$ApiCustomDomainName = "api.prod.memeowhub.com"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
$env:AWS_CLI_FILE_ENCODING = "UTF-8"

$startDirectory = if ([string]::IsNullOrWhiteSpace($PSScriptRoot)) {
  (Get-Location).Path
} else {
  $PSScriptRoot
}
$projectRoot = if (Test-Path -LiteralPath (Join-Path $startDirectory "settings.gradle")) {
  (Resolve-Path -LiteralPath $startDirectory).Path
} else {
  (Resolve-Path -LiteralPath (Join-Path $startDirectory "..")).Path
}
if (-not (Test-Path -LiteralPath (Join-Path $projectRoot "settings.gradle")) -or
    -not (Test-Path -LiteralPath (Join-Path $projectRoot "gradlew.bat"))) {
  throw "Cart 배포 스크립트는 프로젝트 루트 또는 scripts 디렉터리에서 실행해야 합니다: $startDirectory"
}
Set-Location $projectRoot

$templatePath = "infra/cfn/cart/cart.yml"
$moduleDirectory = "cart/adapters/lambda"
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$gitRevision = git rev-parse --short HEAD
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($gitRevision)) {
  throw "Git 커밋 식별자를 확인하지 못했습니다."
}
$scope = "manual/$($gitRevision.Trim())/$deploymentNonce"
$artifactKey = "snapshots/lambda/lambda-cart-adapters/$scope/lambda-cart-adapters.jar"
$stackName = "memeowhub-cart-$DeployEnv"

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) {
    throw $message
  }
}

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks `
    --stack-name $StackName `
    --region $Region `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text

  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

function Get-ShadowJar {
  $jar = Get-ChildItem "$moduleDirectory/build/libs/*-all.jar" -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTimeUtc -Descending |
    Select-Object -First 1 -ExpandProperty FullName

  if ([string]::IsNullOrWhiteSpace($jar)) {
    throw "Cart Lambda shadow JAR was not found: $moduleDirectory"
  }
  return $jar
}

if (-not (Test-Path -LiteralPath $templatePath)) {
  throw "Cart CloudFormation template was not found: $templatePath"
}
if (-not (Get-Command aws -ErrorAction SilentlyContinue)) {
  throw "AWS CLI를 찾을 수 없습니다."
}

aws cloudformation validate-template --template-body "file://$templatePath" --region $Region | Out-Null
Assert-LastExit "Cart CloudFormation template validation failed."

# Cart HTTP API는 공통 세션 검증 Lambda를 REQUEST authorizer로 사용한다.
$sessionAuthorizerArn = Get-StackOutput "memeowhub-user-$DeployEnv" "SessionAuthorizerArn"

$shadowJarTasks = @(":cart:adapters:lambda-cart-adapters:shadowJar")
$gradleArgs = @("--parallel", "--max-workers=4", "--build-cache", "--configuration-cache")
if ($ForceRebuild) {
  $gradleArgs += "--rerun-tasks"
}

& .\gradlew.bat @shadowJarTasks @gradleArgs -x test -x javadoc
Assert-LastExit "Cart Lambda shadow JAR build failed."

$jar = Get-ShadowJar
aws s3 cp $jar "s3://$ArtifactBucket/$artifactKey" --region $Region
Assert-LastExit "Cart artifact upload failed: $artifactKey"

aws s3api head-object --bucket $ArtifactBucket --key $artifactKey --region $Region | Out-Null
Assert-LastExit "Cart artifact verification failed: $artifactKey"

$parameterOverrides = @(
  "ApiName=api-cart",
  "DeployEnv=$DeployEnv",
  "CartTableName=memeowhub-carts-$DeployEnv",
  "CommerceCatalogTableName=memeowhub-commerce-catalog-$DeployEnv",
  "SessionAuthorizerArn=$sessionAuthorizerArn",
  "CorsAllowedOrigin=$CorsAllowedOrigin",
  "ApiCustomDomainName=$ApiCustomDomainName",
  "ArtifactBucket=$ArtifactBucket",
  "ArtifactKey=$artifactKey",
  "Runtime=java17",
  "MemorySize=1536",
  "Timeout=30"
)

aws cloudformation deploy `
  --stack-name $stackName `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $Region `
  --parameter-overrides $parameterOverrides
Assert-LastExit "Cart CloudFormation deploy failed."

if (-not [string]::IsNullOrWhiteSpace($ApiCustomDomainName)) {
  $cartApiId = Get-StackOutput $stackName "CartApiId"
  $mappedApiId = aws apigatewayv2 get-api-mappings `
    --domain-name $ApiCustomDomainName `
    --region $Region `
    --query "Items[?ApiMappingKey=='v1/carts'].ApiId | [0]" `
    --output text
  Assert-LastExit "Cart API custom domain mapping lookup failed."
  if ($mappedApiId.Trim() -ne $cartApiId.Trim()) {
    throw "Cart API custom domain mapping does not point to $cartApiId : $mappedApiId"
  }

  $preflightUrl = "https://$ApiCustomDomainName/v1/carts/items"
  $preflightHeaders = @{
    Origin = $CorsAllowedOrigin
    "Access-Control-Request-Method" = "POST"
    "Access-Control-Request-Headers" = "content-type"
  }
  $preflightPassed = $false
  for ($attempt = 1; $attempt -le 5; $attempt++) {
    try {
      $preflightResponse = Invoke-WebRequest `
        -Uri $preflightUrl `
        -Method Options `
        -Headers $preflightHeaders `
        -TimeoutSec 10 `
        -UseBasicParsing
      if ($preflightResponse.Headers["Access-Control-Allow-Origin"] -eq $CorsAllowedOrigin) {
        $preflightPassed = $true
        break
      }
    } catch {
      # API Gateway 매핑 반영 중에는 OPTIONS 요청이 잠시 실패할 수 있다.
    }
    if ($attempt -lt 5) { Start-Sleep -Seconds 2 }
  }
  if (-not $preflightPassed) {
    throw "Cart CORS preflight verification failed: $preflightUrl / $CorsAllowedOrigin"
  }
}

$functionNames = @(
  "create-cart-item-adapters",
  "get-cart-summary-page-adapters",
  "delete-cart-item-adapters"
)

foreach ($functionName in $functionNames) {
  aws lambda get-function `
    --function-name $functionName `
    --region $Region `
    --query "Configuration.FunctionName" `
    --output text | Out-Null
  Assert-LastExit "Cart Lambda deployment verification failed: $functionName"
}

aws cloudformation describe-stacks `
  --stack-name $stackName `
  --region $Region `
  --query "Stacks[0].Outputs" `
  --output table
Assert-LastExit "Cart CloudFormation outputs could not be read."
