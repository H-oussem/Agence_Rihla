@echo off
rem Rihla : compile, deploie dans Tomcat 8 et ouvre l'interface quand tout repond.
rem   demarrer.bat          compile puis demarre
rem   demarrer.bat rapide   demarre sans recompiler
rem Avant : MySQL demarre et port 8080 libre. Le mot de passe MySQL est demande, jamais enregistre.
setlocal
cd /d "%~dp0"

rem Le JDK 8 de cet ordinateur passe avant le JAVA_HOME general (Java 25)
if exist "%USERPROFILE%\Java\jdk8u514-b01\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\Java\jdk8u514-b01"
if not defined CATALINA_HOME set "CATALINA_HOME=C:\xampp\tomcat"
rem Programmes de Tomcat dans CATALINA_HOME ; reglages et applications dans notre dossier tomcat
set "CATALINA_BASE=%~dp0tomcat"
set "JRE_HOME=%JAVA_HOME%"
if not defined DB_USER set "DB_USER=root"

if not defined JAVA_HOME (echo Definissez JAVA_HOME vers un JDK 1.8. & pause & exit /b 1)
if not exist "%CATALINA_HOME%\bin\startup.bat" (echo Definissez CATALINA_HOME vers le dossier de Tomcat 8. & pause & exit /b 1)
"%JAVA_HOME%\bin\java" -version 2>&1 | findstr /c:"1.8." >nul
if errorlevel 1 (echo Il faut un JDK 1.8 : les versions recentes n'ont plus JAX-WS. & pause & exit /b 1)

for %%p in (8080 8888 8889) do (
  netstat -ano -p TCP | findstr /c:":%%p " | findstr /c:"LISTENING" >nul && (
    echo Le port %%p est deja pris. Lancez arreter.bat, ou arretez Oracle ^(OracleXETNSListener^) pour le port 8080.
    pause
    exit /b 1
  )
)

if defined DB_PASSWORD goto verifier
for /f "usebackq delims=" %%p in (`powershell -NoProfile -Command "$s = Read-Host 'Mot de passe MySQL' -AsSecureString; [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))"`) do set "DB_PASSWORD=%%p"

:verifier
where mysql >nul 2>nul
if errorlevel 1 goto compiler
set "MYSQL_PWD=%DB_PASSWORD%"
mysql -h 127.0.0.1 -P 3306 -u "%DB_USER%" -e "select 1" >nul
if errorlevel 1 (echo MySQL refuse la connexion : verifiez qu'il est demarre et le mot de passe. & pause & exit /b 1)
set "MYSQL_PWD="

:compiler
if /i "%~1"=="rapide" if exist "voyage-service\target\voyage-service.war" goto deployer
where mvn >nul 2>nul
if errorlevel 1 goto sans_maven
echo Compilation...
call mvn -q clean package
if errorlevel 1 (echo La compilation a echoue. & pause & exit /b 1)
goto deployer
:sans_maven
if not exist "voyage-service\target\voyage-service.war" (echo Maven est absent : dans Eclipse, clic droit sur agence-rihla, Run As, Maven install, puis relancez. & pause & exit /b 1)

:deployer
for %%d in (logs temp webapps) do if not exist "%CATALINA_BASE%\%%d" mkdir "%CATALINA_BASE%\%%d"
start "Banque SOAP" "%JAVA_HOME%\bin\java" -jar paiement-soap\target\paiement-soap.jar
start "Facturation SOAP" "%JAVA_HOME%\bin\java" -jar facturation-soap\target\facturation-soap.jar
for %%s in (client-service vol-service hotel-service voiture-service voyage-service notification-service agence-web) do (
  if exist "%CATALINA_BASE%\webapps\%%s" rmdir /s /q "%CATALINA_BASE%\webapps\%%s"
  copy /y "%%s\target\%%s.war" "%CATALINA_BASE%\webapps\" >nul
)
call "%CATALINA_HOME%\bin\startup.bat"

echo Attente des huit services...
set /a essais=0
:attendre
set /a essais+=1
curl -s -m 20 -o "%CATALINA_BASE%\temp\etat.json" http://localhost:8080/voyage-service/api/services
if errorlevel 1 goto encore
findstr /c:"true" "%CATALINA_BASE%\temp\etat.json" >nul || goto encore
findstr /c:"false" "%CATALINA_BASE%\temp\etat.json" >nul || goto pret
:encore
if %essais% geq 100 (
  echo Un service ne repond pas. Regardez tomcat\logs et les fenetres SOAP.
  if exist "%CATALINA_BASE%\temp\etat.json" type "%CATALINA_BASE%\temp\etat.json"
  pause
  exit /b 1
)
ping -n 3 127.0.0.1 >nul
goto attendre

:pret
echo Les huit services repondent.
if not defined RIHLA_SANS_NAVIGATEUR start "" http://localhost:8080/agence-web/
