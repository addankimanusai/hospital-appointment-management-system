@echo off
setlocal
where mvn.cmd >nul 2>nul
if not errorlevel 1 (
  call mvn.cmd %*
  exit /b
)
set "CARECONNECT_MAVEN=%USERPROFILE%\.m2\wrapper\careconnect\apache-maven-3.9.9"
if not exist "%CARECONNECT_MAVEN%\bin\mvn.cmd" (
  powershell -NoProfile -Command "$parent = Split-Path $env:CARECONNECT_MAVEN; New-Item -ItemType Directory -Force -Path $parent | Out-Null; $zip = Join-Path $parent 'maven.zip'; Invoke-WebRequest -ErrorAction Stop 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip' -OutFile $zip; Expand-Archive -ErrorAction Stop -LiteralPath $zip -DestinationPath $parent"
  if errorlevel 1 exit /b 1
)
call "%CARECONNECT_MAVEN%\bin\mvn.cmd" %*

