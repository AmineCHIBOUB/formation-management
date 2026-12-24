@echo off
REM Compile et lance l'application. Ajouter --demo pour l'ouvrir avec des donnees fictives, sans rien enregistrer.
REM Prerequis : un JDK 21 avec JavaFX. Le plus simple est Azul Zulu, choisir "JDK FX".

REM JavaFX vient du JDK s'il l'inclut (Azul Zulu "JDK FX"), sinon du SDK indique par JAVAFX_HOME
set FX=
if not "%JAVAFX_HOME%"=="" set FX=--module-path "%JAVAFX_HOME%\lib"

if exist bin rmdir /s /q bin
mkdir bin
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d bin %FX% --add-modules javafx.controls @sources.txt
set RESULTAT=%errorlevel%
del sources.txt
if not %RESULTAT% equ 0 (
    echo Erreur de compilation. Le JDK contient-il JavaFX ? Voir README.md.
    pause
    exit /b 1
)
xcopy /s /i /q /y src\com\formation\mvc\view\ressources bin\com\formation\mvc\view\ressources > nul
java %FX% --add-modules javafx.controls -cp bin com.formation.mvc.view.MainGUI %*
