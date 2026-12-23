#!/bin/bash
set -o pipefail
# Compila y corre las pruebas de lógica pura (sin Minecraft).
cd "$(dirname "$0")/.."
CP=/opt/gradle-8.14.3/lib/junit-4.13.2.jar:/opt/gradle-8.14.3/lib/hamcrest-core-1.3.jar:/opt/gradle-8.14.3/lib/gson-2.10.jar
OUT=/tmp/vectorga-pruebas
rm -rf $OUT && mkdir -p $OUT
# Clases puras: las que no importan nada de Minecraft ni Forge
PURAS=$(grep -L -E "import (net\.minecraft|net\.minecraftforge|mcjty|com\.mojang)" $(find src/main/java -name '*.java') | grep -vE "VectorgaMod|VectorgaConfig")
TESTS=$(find src/test/java -name '*Test.java')
javac -nowarn -d $OUT -cp $CP $PURAS $TESTS 2>&1 | grep -v "Picked up"
[ ${PIPESTATUS[0]} -eq 0 ] || exit 1
java -cp $OUT:$CP org.junit.runner.JUnitCore $(cd src/test/java && find . -name '*Test.java' | sed 's#^\./##; s/\.java$//; s#/#.#g') 2>&1 | grep -v "Picked up"
