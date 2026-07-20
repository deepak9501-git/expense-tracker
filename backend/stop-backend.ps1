# Stops any Expense Tracker backend holding port 8080 or the H2 file lock.
$ErrorActionPreference = 'SilentlyContinue'

Write-Host 'Stopping processes on port 8080...'
$connections = netstat -ano | Select-String ':8080\s+.*LISTENING'
foreach ($line in $connections) {
    $procId = ($line -split '\s+')[-1]
    if ($procId -match '^\d+$') {
        $p = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if ($p) {
            Write-Host "  Killing PID $procId ($($p.ProcessName))"
            Stop-Process -Id $procId -Force
        }
    }
}

Write-Host 'Stopping leftover Maven/Spring Boot launchers for this project...'
Get-CimInstance Win32_Process |
    Where-Object {
        $_.Name -eq 'java.exe' -and
        $_.CommandLine -match 'expense-tracker\\backend|ExpenseTrackerApplication'
    } |
    ForEach-Object {
        Write-Host "  Killing PID $($_.ProcessId)"
        Stop-Process -Id $_.ProcessId -Force
    }

Start-Sleep -Seconds 1
$stillListening = netstat -ano | Select-String ':8080\s+.*LISTENING'
if ($stillListening) {
    Write-Host 'WARNING: port 8080 may still be in use.' -ForegroundColor Yellow
    $stillListening
} else {
    Write-Host 'Done. Port 8080 is free. You can run: mvn spring-boot:run' -ForegroundColor Green
}
