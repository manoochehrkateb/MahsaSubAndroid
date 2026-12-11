@echo off
setlocal
cd /d "%~dp0"

powershell -NoProfile -Command "$out = foreach ($f in 'mci.txt','mtn.txt') { if (Test-Path $f) { $b = ((Get-Content $f -Raw) -replace '\s','').Replace('-','+').Replace('_','/'); $b = $b.PadRight($b.Length + (4 - $b.Length %% 4) %% 4, '='); [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($b)).Trim() } else { Write-Host ('Missing: ' + $f) } }; if (@($out).Count -gt 0) { (@($out) -join [Environment]::NewLine) | Set-Clipboard; Write-Host ('Copied ' + @($out).Count + ' file(s) to clipboard.') } else { Write-Host 'Nothing copied.' }"

echo.
echo Now in v2rayN: Servers - Import bulk URLs from clipboard.
pause