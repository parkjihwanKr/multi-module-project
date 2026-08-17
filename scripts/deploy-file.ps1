param(
  [ValidateSet("dev", "prod")]
  [string]$DeployEnv = "dev",
  [string]$Region = "ap-northeast-2",
  [string]$Profile = "memeowhub-admin",
  [string]$ArtifactBucket = "maven-meme-commerce-apne2",
  [ValidateSet("true", "false")]
  [string]$EnableUploadsPresignSnapStart = "true",
  [int]$UploadsPresignProvisionedConcurrency = 0,
  [ValidateSet("true", "false")]
  [string]$EnableFileOutboxConsumers = "true"
)

$ErrorActionPreference = "Stop"
$repositoryRoot = "C:\Users\user\intellij-workspace\multi-module-project"
Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

$scope = "manual/$(git rev-parse --short HEAD)"
$httpArtifactKey = "snapshots/lambda/lambda-file-adapters/$scope/lambda-file-adapters.jar"
$createArtifactKey = "snapshots/lambda/lambda-file-create/$scope/lambda-file-create.jar"
$eventArtifactKey = "snapshots/lambda/lambda-file-event/$scope/lambda-file-event.jar"
$stackName = "memeowhub-file-$DeployEnv"
$authStackName = "memeowhub-auth-$DeployEnv"
$mavenRepo = "s3://$ArtifactBucket/snapshots/maven"
$libVersion = "1.0.0-SNAPSHOT"

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) {
    throw $message
  }
}

function Assert-Value([string]$name, [string]$value) {
  if ([string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "$name is empty or missing."
  }
}

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks `
    --stack-name $StackName `
    --region $Region --profile $Profile `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text

  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

$credentials = aws configure export-credentials --profile $Profile --format process | ConvertFrom-Json
Assert-LastExit "Failed to export AWS credentials."
$env:AWS_ACCESS_KEY_ID = $credentials.AccessKeyId
$env:AWS_SECRET_ACCESS_KEY = $credentials.SecretAccessKey
$env:AWS_SESSION_TOKEN = $credentials.SessionToken
$env:AWS_REGION = $Region

$accountId = aws sts get-caller-identity --region $Region --profile $Profile --query "Account" --output text
Assert-LastExit "AWS profile validation failed."
Assert-Value "AccountId" $accountId

$cognitoClientId = Get-StackOutput $authStackName "UserPoolClientId"
$cognitoUserPoolId = Get-StackOutput $authStackName "UserPoolId"

$fileModules = @(
  ":file:api:file-api", ":file:contract:file-contract", ":file:domain:file-domain", ":file:port:file-port",
  ":file:port:file-event-port", ":file:port:file-export", ":file:port:file-create", ":file:app:file-app",
  ":file:app:file-event-app", ":file:wiring:file-wiring", ":file:wiring:file-event-wiring", ":file:wiring:file-export-wiring",
  ":file:wiring:file-create-wiring", ":file:infra:file-infra", ":file:infra:file-ddb-infra", ":file:infra:file-event-infra",
  ":file:infra:file-export-infra", ":file:infra:file-outbox-infra", ":file:infra:file-create-infra", ":file:infra:file-s3-infra"
)

for ($start = 0; $start -lt $fileModules.Count; $start += 4) {
  $end = [Math]::Min($start + 3, $fileModules.Count - 1)
  $publishTasks = @($fileModules[$start..$end] | ForEach-Object { "${_}:publish" })
  & .\gradlew.bat @publishTasks "-PmavenRepoUrl=$mavenRepo" "-PlibVersion=$libVersion" -x test -x javadoc --parallel --max-workers=4
  Assert-LastExit "File library Maven publish failed: $($fileModules[$start..$end] -join ', ')"
}

& .\gradlew.bat `
  :file:adapters:lambda-file-adapters:shadowJar `
  :file:adapters:lambda-file-create:shadowJar `
  :file:adapters:lambda-file-event:shadowJar `
  -x test -x javadoc --configuration-cache --parallel -Dorg.gradle.workers.max=2
Assert-LastExit "File Lambda shadow JAR build failed."

$artifacts = @(
  @{ Jar = Join-Path $repositoryRoot "file\adapters\lambda\build\libs\lambda-file-adapters-0.0.1-SNAPSHOT-all.jar"; Key = $httpArtifactKey },
  @{ Jar = Join-Path $repositoryRoot "file\adapters\lambda-create\build\libs\lambda-file-create-0.0.1-SNAPSHOT-all.jar"; Key = $createArtifactKey },
  @{ Jar = Join-Path $repositoryRoot "file\adapters\lambda-event\build\libs\lambda-file-event-0.0.1-SNAPSHOT-all.jar"; Key = $eventArtifactKey }
)

foreach ($artifact in $artifacts) {
  if (!(Test-Path -LiteralPath $artifact.Jar)) {
    throw "File Lambda artifact was not found: $($artifact.Jar)"
  }

  aws s3 cp $artifact.Jar "s3://$ArtifactBucket/$($artifact.Key)" --region $Region --profile $Profile
  Assert-LastExit "File Lambda artifact upload failed: $($artifact.Key)"

  aws s3api head-object --bucket $ArtifactBucket --key $artifact.Key --region $Region --profile $Profile `
    --query "{Key:Key,Size:ContentLength}" --output table
}

# 템플릿 검증 및 CFN 배포
aws cloudformation validate-template `
  --template-body "file://infra/cfn/file/file.yml" `
  --region $Region --profile $Profile | Out-Null

aws cloudformation deploy `
  --stack-name $stackName `
  --template-file "infra/cfn/file/file.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $Region --profile $Profile `
  --parameter-overrides `
    DeployEnv=$DeployEnv `
    ApiName="api-file" `
    ArtifactBucket=$ArtifactBucket `
    ArtifactKey=$httpArtifactKey `
    RegisterUploadedFilesArtifactKey=$createArtifactKey `
    FileEventArtifactKey=$eventArtifactKey `
    Runtime="java17" `
    MemorySize="1536" `
    Timeout="30" `
    UsersTableName="memeowhub-users-$DeployEnv" `
    CognitoClientId=$cognitoClientId `
    CognitoUserPoolId=$cognitoUserPoolId `
    CreateCustomDomainMapping="true" `
    ApiCustomDomainName="api.prod.memeowhub.com" `
    EnableUploadsPresignSnapStart=$EnableUploadsPresignSnapStart `
    UploadsPresignProvisionedConcurrency=$UploadsPresignProvisionedConcurrency `
    EnableFileOutboxConsumers=$EnableFileOutboxConsumers
