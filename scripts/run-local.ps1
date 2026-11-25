# Runs the API on http://localhost:8080 with a temporary database and sample data.
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Java\jdk-17" }
Set-Location (Join-Path $PSScriptRoot "..\backend")
& ".\mvnw.cmd" -q spring-boot:test-run "-Dspring-boot.run.main-class=com.eventqr.LocalDevApplication"
