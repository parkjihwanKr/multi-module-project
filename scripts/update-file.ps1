param(
  [ValidateSet("dev", "prod")]
  [string]$DeployEnv = "dev",
  [string]$Region = "ap-northeast-2",
  [string]$Profile = "memeowhub-admin",
  [string]$ArtifactKey,
  [string]$RegisterUploadedFilesArtifactKey,
  [string]$FileEventArtifactKey,
  [string]$MemeEmojiTableName
)

$ErrorActionPreference = "Stop"

# 스크립트 실행 시에는 PSScriptRoot를 쓰고, 콘솔에서 일부를 실행할 때는 현재 경로를 쓴다.
$repositoryRoot = $(if ([string]::IsNullOrWhiteSpace($PSScriptRoot)) {
  (Get-Location).Path
} else {
  Split-Path -Parent $PSScriptRoot
})
$stackName = "memeowhub-file-$DeployEnv"
$templateSource = Join-Path $repositoryRoot "infra/cfn/file/file.yml"
$templatePath = Join-Path $env:TEMP "$stackName-cfn.yml"

function Assert-LastExit([string]$message) {
  if ($LASTEXITCODE -ne 0) {
    throw $message
  }
}

function Get-CurrentStackParameters {
  $stackJson = aws cloudformation describe-stacks `
    --stack-name $stackName `
    --region $Region `
    --profile $Profile `
    --output json
  Assert-LastExit "CloudFormation stack 조회에 실패했습니다: $stackName"

  $parameters = [ordered]@{}
  foreach ($parameter in (($stackJson | ConvertFrom-Json).Stacks[0].Parameters)) {
    $parameters[$parameter.ParameterKey] = $parameter.ParameterValue
  }
  return $parameters
}

function Get-StackOutput {
  param(
    [string]$StackName,
    [string]$OutputKey
  )

  $value = aws cloudformation describe-stacks `
    --stack-name $StackName `
    --region $Region `
    --profile $Profile `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text
  Assert-LastExit "CloudFormation output 조회에 실패했습니다: $StackName / $OutputKey"

  if ([string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "CloudFormation output이 없습니다: $StackName / $OutputKey"
  }
  return $value
}

function Set-OptionalParameter {
  param(
    [System.Collections.IDictionary]$Parameters,
    [string]$Name,
    [string]$Value
  )

  if (-not [string]::IsNullOrWhiteSpace($Value)) {
    $Parameters[$Name] = $Value
  }
}

try {
  Set-Location $repositoryRoot

  # Windows AWS CLI의 템플릿 인코딩 문제를 피하기 위해 배포용 ASCII 사본을 만든다.
  $templateBody = Get-Content -LiteralPath $templateSource -Raw
  $templateBody = [regex]::Replace($templateBody, '[\u0085\u2028\u2029]', "`n")
  $templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
  Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

  $parameters = Get-CurrentStackParameters
  $parameters["DeployEnv"] = $DeployEnv
  if ([string]::IsNullOrWhiteSpace($MemeEmojiTableName)) {
    $MemeEmojiTableName = Get-StackOutput "memeowhub-meme-emoji-$DeployEnv" "MemeEmojiTableName"
  }
  # 밈모지 스택이 실제 생성한 테이블명을 사용한다.
  $parameters["MemeEmojiTableName"] = $MemeEmojiTableName
  Set-OptionalParameter $parameters "ArtifactKey" $ArtifactKey
  Set-OptionalParameter $parameters "RegisterUploadedFilesArtifactKey" $RegisterUploadedFilesArtifactKey
  Set-OptionalParameter $parameters "FileEventArtifactKey" $FileEventArtifactKey

  $requiredParameters = @(
    "ArtifactBucket", "ArtifactKey", "RegisterUploadedFilesArtifactKey",
    "FileEventArtifactKey", "SessionAuthorizerArn", "MemeEmojiTableName"
  )
  foreach ($name in $requiredParameters) {
    if ([string]::IsNullOrWhiteSpace([string]$parameters[$name])) {
      throw "필수 CloudFormation 파라미터가 없습니다: $name"
    }
  }

  $parameterOverrides = @(
    $parameters.GetEnumerator() | ForEach-Object { "$($_.Key)=$($_.Value)" }
  )

  aws cloudformation validate-template `
    --template-body "file://$templatePath" `
    --region $Region `
    --profile $Profile | Out-Null
  Assert-LastExit "CloudFormation 템플릿 검증에 실패했습니다."

  aws cloudformation deploy `
    --stack-name $stackName `
    --template-file $templatePath `
    --capabilities CAPABILITY_NAMED_IAM `
    --no-fail-on-empty-changeset `
    --region $Region `
    --profile $Profile `
    --parameter-overrides $parameterOverrides
  Assert-LastExit "CloudFormation stack 업데이트에 실패했습니다: $stackName"

  Write-Host "CloudFormation stack 업데이트가 완료되었습니다: $stackName"
} finally {
  Remove-Item -LiteralPath $templatePath -Force -ErrorAction SilentlyContinue
}
