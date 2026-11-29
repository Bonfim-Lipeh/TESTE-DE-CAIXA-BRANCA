#!/usr/bin/env bash
# Compila e executa os testes do ORIGINAL e do REVISADO (Linux, macOS ou Git Bash).
# Uso (na raiz do repositório):  bash testes/executar-testes.sh
# Evidências geradas: evidencias/etapa3/resultado-original.(txt|md) e resultado-revisado.(txt|md)
set -euo pipefail
cd "$(dirname "$0")/.."

JAVAC="$(command -v javac)"
JAVA="$(dirname "$JAVAC")/java"          # mesmo JDK do javac
H2=testes/lib/h2-2.2.224.jar
H2_SHA1=7bdade27d8cd197d9b5ce9dc251f41d2edc5f7ad
SEP=":"; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";";; esac

if [ ! -f "$H2" ]; then
  mkdir -p testes/lib
  M2="$HOME/.m2/repository/com/h2database/h2/2.2.224/h2-2.2.224.jar"
  if [ -f "$M2" ]; then cp "$M2" "$H2"
  else curl -fsSL -o "$H2" https://repo1.maven.org/maven2/com/h2database/h2/2.2.224/h2-2.2.224.jar; fi
fi
echo "$H2_SHA1  $H2" | sha1sum -c --quiet - || { echo "SHA-1 do H2 não confere"; exit 2; }

rm -rf build && mkdir -p build/original-src build/classes evidencias/etapa3
# A-18: o original não compila com o nome original.java; compila-se uma CÓPIA com o nome da classe.
cp original/original.java build/original-src/AutenticacaoLegada.java

echo ">> Compilando original (cópia), revisado e testes..."
"$JAVAC" -encoding UTF-8 -Xlint:all -d build/classes -cp "$H2" \
  build/original-src/AutenticacaoLegada.java $(find revisado/src testes -name '*.java')

echo ">> Executando testes do ORIGINAL"
"$JAVA" -Dstdout.encoding=UTF-8 -cp "build/classes${SEP}${H2}" TestesOriginal

echo ">> Executando testes do REVISADO"
set +e
"$JAVA" -Dstdout.encoding=UTF-8 -cp "build/classes${SEP}${H2}" TestesRevisado
CODIGO=$?
set -e
echo; echo ">> Evidências em evidencias/etapa3/ (código de saída do revisado: $CODIGO)"
exit $CODIGO
