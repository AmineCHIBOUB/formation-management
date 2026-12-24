@echo off
REM Lance les tests JUnit 5. JavaFX n'est pas necessaire : les tests portent sur le modele et les controleurs.
REM JUnit est telecharge dans lib\ au premier lancement.

set VERSION=1.10.2
set JUNIT=lib\junit-platform-console-standalone-%VERSION%.jar
if not exist lib mkdir lib
if not exist "%JUNIT%" curl -fL -o "%JUNIT%" https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/%VERSION%/junit-platform-console-standalone-%VERSION%.jar

if exist bin-test rmdir /s /q bin-test
mkdir bin-test
dir /s /b src\com\formation\mvc\model\*.java src\com\formation\mvc\controller\*.java test\*.java > sources.txt
javac -encoding UTF-8 -d bin-test -cp "%JUNIT%" @sources.txt
set RESULTAT=%errorlevel%
del sources.txt
if %RESULTAT% equ 0 java -jar "%JUNIT%" execute -cp bin-test --scan-classpath
pause
