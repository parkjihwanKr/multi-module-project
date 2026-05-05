$ErrorActionPreference = "Stop"

# C:\root\multi-module-project> .\docs\openapi\serve.ps1
python -m http.server 8088 --directory docs/openapi
