@echo off
rem Arrete Tomcat, puis les deux services SOAP de Rihla.
setlocal
if exist "%USERPROFILE%\Java\jdk8u514-b01\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\Java\jdk8u514-b01"
set "JRE_HOME=%JAVA_HOME%"
if not defined CATALINA_HOME set "CATALINA_HOME=C:\xampp\tomcat"
set "CATALINA_BASE=%~dp0tomcat"
call "%CATALINA_HOME%\bin\shutdown.bat"
rem Seulement les java.exe qui executent nos deux .jar
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.Name -eq 'java.exe' -and $_.CommandLine -match '-jar (paiement|facturation)-soap.target' } | ForEach-Object { Stop-Process -Id $_.ProcessId }"
