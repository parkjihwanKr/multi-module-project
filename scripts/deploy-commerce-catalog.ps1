# Commerce Catalog 책임별 Lambda artifact를 빌드하고 배포한다.
Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$scope = "manual/$(git rev-parse --short HEAD)/$deploymentNonce"
$authStackName = "memeowhub-user-$deployEnv"

$cognitoClientId = aws cloudformation describe-stacks `
  --stack-name $authStackName `
  --region $region `
  --query "Stacks[0].Parameters[?ParameterKey=='CognitoClientId'].ParameterValue | [0]" `
  --output text
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($cognitoClientId) -or $cognitoClientId -eq "None") {
  throw "CognitoClientId를 조회하지 못했습니다."
}

$cognitoUserPoolId = aws cloudformation describe-stacks `
  --stack-name $authStackName `
  --region $region `
  --query "Stacks[0].Parameters[?ParameterKey=='CognitoUserPoolId'].ParameterValue | [0]" `
  --output text
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($cognitoUserPoolId) -or $cognitoUserPoolId -eq "None") {
  throw "CognitoUserPoolId를 조회하지 못했습니다."
}

$artifacts = @(
  [PSCustomObject]@{
    Name = "commerce-catalog-adapters"
    GradleTask = ":commerce-catalog:adapters:lambda-commerce-catalog-adapters:shadowJar"
    JarDirectory = "commerce-catalog\adapters\lambda\build\libs"
    ParameterName = "CatalogArtifactKey"
  },
  [PSCustomObject]@{
    Name = "commerce-catalog-search-adapters"
    GradleTask = ":commerce-catalog:adapters:lambda-search:shadowJar"
    JarDirectory = "commerce-catalog\adapters\lambda-search\build\libs"
    ParameterName = "SearchArtifactKey"
  },
  [PSCustomObject]@{
    Name = "commerce-catalog-stream-event-adapters"
    GradleTask = ":commerce-catalog:adapters:lambda-stream-event:shadowJar"
    JarDirectory = "commerce-catalog\adapters\lambda-stream-event\build\libs"
    ParameterName = "StreamEventArtifactKey"
  },
  [PSCustomObject]@{
    Name = "commerce-catalog-consumer-event-adapters"
    GradleTask = ":commerce-catalog:adapters:lambda-consumer-event:shadowJar"
    JarDirectory = "commerce-catalog\adapters\lambda-consumer-event\build\libs"
    ParameterName = "ConsumerEventArtifactKey"
  },
  [PSCustomObject]@{
    Name = "commerce-catalog-schedule-event-adapters"
    GradleTask = ":commerce-catalog:adapters:lambda-schedule-event:shadowJar"
    JarDirectory = "commerce-catalog\adapters\lambda-schedule-event\build\libs"
    ParameterName = "ScheduleEventArtifactKey"
  }
)

# 1) 책임별 fatJar 빌드
& .\gradlew.bat @($artifacts.GradleTask) -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) {
  throw "Commerce Catalog Lambda shadow JAR build failed"
}

# 2) 책임별 artifact 업로드 및 CloudFormation 파라미터 구성
$artifactParameters = @{}
foreach ($artifact in $artifacts) {
  $jar = Get-ChildItem (Join-Path $artifact.JarDirectory "*-all.jar") |
    Sort-Object LastWriteTimeUtc -Descending |
    Select-Object -First 1 -ExpandProperty FullName

  if ([string]::IsNullOrWhiteSpace($jar)) {
    throw "$($artifact.Name) shadow JAR was not found"
  }

  $artifactKey = "snapshots/lambda/$($artifact.Name)/$scope/$($artifact.Name).jar"
  aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
  if ($LASTEXITCODE -ne 0) {
    throw "$($artifact.Name) JAR upload failed"
  }

  aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
  if ($LASTEXITCODE -ne 0) {
    throw "$($artifact.Name) artifact verification failed"
  }

  $artifactParameters[$artifact.ParameterName] = $artifactKey
}

$requiredArtifactParameters = @(
  "CatalogArtifactKey",
  "SearchArtifactKey",
  "StreamEventArtifactKey",
  "ConsumerEventArtifactKey",
  "ScheduleEventArtifactKey"
)

$artifactOverrides = @(
  foreach ($parameterName in $requiredArtifactParameters) {
    $artifactKey = $artifactParameters[$parameterName]
    if ([string]::IsNullOrWhiteSpace($artifactKey)) {
      throw "Artifact upload did not produce '$parameterName'.
      Run the entire deploy-commerce-catalog.ps1 script; do not run only its CloudFormation section."
    }

    "$parameterName=$artifactKey"
  }
)

if ($artifactOverrides.Count -ne $requiredArtifactParameters.Count) {
  throw "Expected $($requiredArtifactParameters.Count) artifact parameters but generated $($artifactOverrides.Count)."
}

Write-Host "Uploaded CloudFormation artifact parameters"
$artifactOverrides | ForEach-Object { Write-Host "  $_" }

# 3) Commerce Catalog CloudFormation
$catalogStackName = "memeowhub-commerce-catalog-$deployEnv"
$catalogTableName = "memeowhub-commerce-catalog-$deployEnv"
$commerceCatalogOutboxTableName = "memeowhub-commerce-catalog-outbox-$deployEnv"
$usersTableName = "memeowhub-users-$deployEnv"
$productsTableName = "memeowhub-products-$deployEnv"
$emojisTableName = "memeowhub-emojis-$deployEnv"
$memeEmojisTableName = "memeowhub-meme-emojis-$deployEnv"
$commerceMetricTableName = "memeowhub-commerce-metric-$deployEnv"

$parameterOverrides = [string[]]@(
  "ApiName=api-commerce-catalog",
  "DeployEnv=$deployEnv",
  "CognitoClientId=$cognitoClientId",
  "CognitoUserPoolId=$cognitoUserPoolId",
  "CatalogTableName=$catalogTableName",
  "CommerceCatalogOutboxTableName=$commerceCatalogOutboxTableName",
  "CommerceMetricTableName=$commerceMetricTableName",
  "UsersTableName=$usersTableName",
  "ProductsTableName=$productsTableName",
  "EmojisTableName=$emojisTableName",
  "MemeEmojisTableName=$memeEmojisTableName",
  "DeploymentNonce=$deploymentNonce",
  "ArtifactBucket=$artifactBucket",
  "Runtime=java17",
  "MemorySize=1536",
  "Timeout=30",
  "SearchMemorySize=1536",
  "SearchTimeout=10",
  "StreamBatchSize=10",
  "CommerceCatalogSearchIndexName=commerce-catalog",
  "EnableOpenSearch=false"
) + $artifactOverrides

$emptyArtifactOverrides = @($artifactOverrides | Where-Object { $_ -match "=$" })
if ($emptyArtifactOverrides.Count -gt 0) {
  throw "CloudFormation artifact parameter validation failed: $($emptyArtifactOverrides -join ', ')"
}

aws cloudformation validate-template `
  --template-body "file://infra/cfn/commercecatalog/commerce.catalog.yml" `
  --region $region
if ($LASTEXITCODE -ne 0) {
  throw "Commerce Catalog CloudFormation template validation failed"
}

$deployArguments = @(
  "cloudformation", "deploy",
  "--stack-name", $catalogStackName,
  "--template-file", "infra/cfn/commercecatalog/commerce.catalog.yml",
  "--capabilities", "CAPABILITY_NAMED_IAM",
  "--no-fail-on-empty-changeset",
  "--region", $region,
  "--parameter-overrides"
) + $parameterOverrides

& aws @deployArguments

if ($LASTEXITCODE -ne 0) {
  throw "Commerce Catalog CloudFormation deploy failed"
}
