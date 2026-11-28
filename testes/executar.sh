#!/usr/bin/env bash
# Uso (na raiz do repositório): bash testes/executar.sh
set -u
rm -rf out && mkdir -p out evidencias
javac -encoding UTF-8 -d out original/*.java revisado/*.java testes/*.java || exit 1
{ java -version 2>&1; echo; java -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp out TestesOriginal; echo "codigo_saida=$?"; } | tee evidencias/saida_original.txt
echo
{ java -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp out TestesRevisado; echo "codigo_saida=$?"; } | tee evidencias/saida_revisado.txt
