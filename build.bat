@echo off
REM Necessite un JDK 25 et un acces reseau au premier telechargement Gradle.
REM Lance les tests du moteur independant puis genere le JAR NeoForge.
call gradlew.bat --no-daemon coreTests jar
if errorlevel 1 (
  echo Echec de la compilation ou des tests.
  exit /b 1
)
echo Build termine : build\libs\emero-3.2.0.jar

echo.
pause
