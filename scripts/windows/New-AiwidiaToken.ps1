param(
    [string]$Scope = "User"
)
$ErrorActionPreference = "Stop"
$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$token = [Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+','-').Replace('/','_')
[Environment]::SetEnvironmentVariable("AIWIDIA_AGENT_TOKEN", $token, $Scope)
Write-Host "Token acak disimpan pada Windows Environment Variables ($Scope)."
Write-Host "Salin token ini ke konfigurasi rahasia bridge yang berjalan pada host yang sama:"
Write-Host $token
Write-Warning "Jangan commit token ini ke Git, jangan kirim ke chat, dan jangan masukkan ke APK."
