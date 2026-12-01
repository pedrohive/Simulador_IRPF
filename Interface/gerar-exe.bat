@echo off
rem Gera o aplicativo "Simulador IRPF.exe" (com Java embutido) em dist\Simulador IRPF\
cd /d "%~dp0"

rem Acha o jpackage: pelo JAVA_HOME, pela pasta do "java" do PATH, ou pelo PATH
set "JPACKAGE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
if not defined JPACKAGE (
  for /f "tokens=1,* delims==" %%a in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.home ="') do call :usarJavaHome "%%b"
)
if not defined JPACKAGE for /f "delims=" %%i in ('where jpackage 2^>nul') do if not defined JPACKAGE set "JPACKAGE=%%i"
if not defined JPACKAGE (
  echo Nao encontrei o jpackage. Instale um JDK 23 ou mais novo e configure o JAVA_HOME.
  goto :erro
)

call "%~dp0..\mvnw.cmd" -q -f "%~dp0pom.xml" package -DskipTests || goto :erro

if exist dist rmdir /s /q dist
"%JPACKAGE%" --type app-image --name "Simulador IRPF" ^
  --input target --main-jar simulador-irpf.jar --main-class br.com.simulador.irpf.Launcher ^
  --add-modules java.base,java.desktop,java.logging,java.xml,java.prefs,jdk.unsupported,java.net.http,jdk.xml.dom,jdk.localedata ^
  --java-options "-Dfile.encoding=UTF-8" --dest dist || goto :erro

echo.
echo Pronto: dist\Simulador IRPF\Simulador IRPF.exe
pause
exit /b 0

:erro
echo Falha ao gerar o aplicativo.
pause
exit /b 1

:usarJavaHome
rem Recebe " C:\caminho\do\jdk" (com espaco no inicio) e tira o espaco
set "JH=%~1"
if "%JH:~0,1%"==" " set "JH=%JH:~1%"
if exist "%JH%\bin\jpackage.exe" set "JPACKAGE=%JH%\bin\jpackage.exe"
exit /b 0
