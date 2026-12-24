#!/bin/sh
# Compile et lance l'application sous Linux ou macOS. Ajouter --demo pour des données fictives.
set -e
cd "$(dirname "$0")"
mkdir -p bin
FX=""
[ -z "$JAVAFX_HOME" ] || FX="--module-path $JAVAFX_HOME/lib"
javac -encoding UTF-8 -d bin $FX --add-modules javafx.controls $(find src -name '*.java')
cp -R src/com/formation/mvc/view/ressources bin/com/formation/mvc/view/
exec java $FX --add-modules javafx.controls -cp bin com.formation.mvc.view.MainGUI "$@"
