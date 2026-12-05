#!/usr/bin/env bash
# Roda as medições da Questão 3 (navegador simulado) e grava em resultados/q3.csv.
#
# A janela não pode ser controlada por um script, então a medição usa o
# questao3.MedirLote: o mesmo carregamento simulado da janela, pelo terminal.
#
# Uso (a partir da raiz do projeto):
#   ./scripts/medir_q3.sh
#
# Parâmetros por variáveis de ambiente:
#   PAGINAS=12 ATRASO=100 THREADS="1 2 4 8" ./scripts/medir_q3.sh

set -euo pipefail

PAGINAS=${PAGINAS:-12}
ATRASO=${ATRASO:-100}
THREADS=${THREADS:-"1 2 3 4 6 12 16"}

cd "$(dirname "$0")/.."
if [ ! -d src/questao3 ]; then
    echo "Erro: não encontrei src/questao3. Rode o script de dentro do projeto." >&2
    exit 1
fi

echo "Compilando..."
mkdir -p bin
javac -d bin $(find src -name '*.java')

esperado=$((PAGINAS * 3 * ATRASO))
echo "CPUs lógicas: $(getconf _NPROCESSORS_ONLN 2>/dev/null || echo '?')"
echo "Lote de $PAGINAS páginas, $ATRASO ms por etapa (uma por vez: ~$esperado ms)"
echo "Threads: $THREADS"
echo

falhas=0
medir() {
    # Só mostra o resumo do lote; as mensagens de cada etapa são omitidas
    if ! java -cp bin questao3.MedirLote "$@" | grep -E "^(==|   )"; then
        echo "[FALHOU] MedirLote $*"
        falhas=$((falhas + 1))
    fi
}

echo "-- Sequencial"
medir sequencial "$PAGINAS" "$ATRASO"
for t in $THREADS; do
    echo "-- $t thread(s)"
    medir threads "$PAGINAS" "$ATRASO" "$t"
done

echo
echo "Resultados gravados em resultados/q3.csv"
if [ "$falhas" -gt 0 ]; then
    echo "ATENÇÃO: $falhas execução(ões) falharam; veja as mensagens acima." >&2
fi
