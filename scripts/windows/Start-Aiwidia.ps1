param(
    [Parameter(Mandatory = $true)]
    [string]$DesktopExe,
    [string]$ModelPath = $env:AIWIDIA_GGUF_PATH,
    [string]$BridgePath = (Join-Path $PSScriptRoot "..\..\services\whatsapp-bridge")
)

$ErrorActionPreference = "Stop"

function Require-Env([string]$Name) {
    $value = [Environment]::GetEnvironmentVariable($Name, "Process")
    if ([string]::IsNullOrWhiteSpace($value)) {
        throw "Environment variable $Name belum diatur. Atur di Windows Environment Variables, lalu buka terminal baru."
    }
    return $value
}

$node = Get-Command node -ErrorAction SilentlyContinue
if (-not $node) { throw "Node.js 20+ belum terpasang." }
$nodeVersion = (& node --version).Trim()
if ($nodeVersion -notmatch '^v(2[0-9]|[3-9][0-9])\.') {
    throw "Node.js 20 atau lebih baru diperlukan. Versi terdeteksi: $nodeVersion"
}

if (-not (Test-Path $DesktopExe)) { throw "Executable Aiwidia tidak ditemukan: $DesktopExe" }
if (-not (Test-Path $ModelPath)) { throw "Model GGUF tidak ditemukan: $ModelPath" }
if (-not (Test-Path (Join-Path $BridgePath "server.mjs"))) { throw "Folder bridge tidak valid: $BridgePath" }

$env:AIWIDIA_GGUF_PATH = (Resolve-Path $ModelPath).Path
$env:AIWIDIA_AGENT_TOKEN = Require-Env "AIWIDIA_AGENT_TOKEN"
if ($env:AIWIDIA_AGENT_TOKEN.Length -lt 32) { throw "AIWIDIA_AGENT_TOKEN harus minimal 32 karakter." }
$env:AIWIDIA_AGENT_URL = "http://127.0.0.1:8765/v1/whatsapp/reply"
$env:AIWIDIA_AGENT_PORT = "8765"

foreach ($name in @("WHATSAPP_VERIFY_TOKEN", "META_APP_SECRET", "WHATSAPP_ACCESS_TOKEN", "WHATSAPP_PHONE_NUMBER_ID")) {
    [void](Require-Env $name)
}

$logDir = Join-Path $env:LOCALAPPDATA "Aiwidia\logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null

$agent = Start-Process -FilePath $DesktopExe -ArgumentList "--whatsapp-server" -PassThru -WorkingDirectory (Split-Path $DesktopExe) -RedirectStandardOutput (Join-Path $logDir "agent.out.log") -RedirectStandardError (Join-Path $logDir "agent.err.log")
Start-Sleep -Seconds 5
if ($agent.HasExited) { throw "Aiwidia local agent berhenti saat startup. Periksa $logDir\agent.err.log" }

$bridge = Start-Process -FilePath $node.Source -ArgumentList "server.mjs" -PassThru -WorkingDirectory $BridgePath -RedirectStandardOutput (Join-Path $logDir "bridge.out.log") -RedirectStandardError (Join-Path $logDir "bridge.err.log")
Start-Sleep -Seconds 2
if ($bridge.HasExited) { Stop-Process -Id $agent.Id -Force -ErrorAction SilentlyContinue; throw "WhatsApp bridge berhenti saat startup. Periksa $logDir\bridge.err.log" }

Write-Host "Aiwidia agent PID: $($agent.Id)"
Write-Host "WhatsApp bridge PID: $($bridge.Id)"
Write-Host "Agent lokal: http://127.0.0.1:8765/health"
Write-Host "Bridge lokal: http://127.0.0.1:8080/health"
Write-Host "Log: $logDir"
Write-Warning "Jangan expose port 8765. Publikasikan hanya bridge 8080 melalui HTTPS tunnel."
