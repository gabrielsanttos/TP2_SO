#!/usr/bin/env bash
# Roda as medições da Questão 1 (produto escalar) e grava em resultados/q1.csv.
#
# Uso (a partir da raiz do projeto):
#   ./scripts/medir_q1.sh
#
# Tamanhos e threads podem ser trocados por variáveis de ambiente:
#   TAMANHOS="1000000 10000000" THREADS="1 2 4" ./scripts/medir_q1.sh
#
# O maior tamanho padrão (100 milhões) usa cerca de 800 MB de memória. Se der
# falta de memória, aumente o limite da JVM (JAVA_OPTS="-Xmx2g") ou tire esse
# tamanho da lista.
#
# Dicas para medições confiáveis: feche outros programas, deixe o notebook na
# tomada e não use o computador enquanto o script roda.

set -euo pipefail

TAMANHOS=${TAMANHOS:-"1000 10000 100000 1000000 10000000 100000000"}
THREADS=${THREADS:-"1 2 4 8 16"}
JAVA_OPTS=${JAVA_OPTS:-}

cd "$(dirname "$0")/.."
if [ ! -d src/questao1 ]; then
    echo "Erro: não encontrei src/questao1. Rode o script de dentro do projeto." >&2
    exit 1
fi

echo "Compilando..."
mkdir -p bin
javac -d bin $(find src -name '*.java')

echo "CPUs lógicas: $(getconf _NPROCESSORS_ONLN 2>/dev/null || echo '?')"
echo "Tamanhos: $TAMANHOS"
echo "Threads:  $THREADS"
echo

falhas=0
for tam in $TAMANHOS; do
    printf "Tamanho %s: sequencial" "$tam"
    # shellcheck disable=SC2086
    if ! printf "%s\n" "$tam" | java $JAVA_OPTS -cp bin questao1.Q1Sequencial > /dev/null 2>&1; then
        printf " [FALHOU]"
        falhas=$((falhas + 1))
    fi

    for t in $THREADS; do
        printf ", %s thread(s)" "$t"
        # shellcheck disable=SC2086
        saida=$(printf "%s\n%s\n" "$t" "$tam" | java $JAVA_OPTS -cp bin questao1.Q1Threads 2>&1) || true
        if ! grep -q "Conferência: resultado igual" <<< "$saida"; then
            printf " [FALHOU]"
            falhas=$((falhas + 1))
        fi
    done
    echo
done

echo
echo "Resultados gravados em resultados/q1.csv"
if [ "$falhas" -gt 0 ]; then
    echo "ATENÇÃO: $falhas execução(ões) falharam (pode ser falta de memória nos maiores tamanhos)." >&2
fi

# Resumo com o speedup (precisa de python3; se não houver, o CSV já está salvo)
if command -v python3 > /dev/null; then
    echo
    TAMANHOS="$TAMANHOS" THREADS="$THREADS" python3 - <<'EOF'
import csv, os

linhas = list(csv.DictReader(open("resultados/q1.csv", encoding="utf-8")))
if not linhas:
    raise SystemExit
# Considera só esta máquina (a CPU da última linha gravada) e a medição mais recente de cada caso
cpu = linhas[-1]["cpu"]
seq, par = {}, {}
for r in linhas:
    if r["cpu"] != cpu:
        continue
    if r["programa"] == "Q1Sequencial":
        seq[r["tamanho"]] = float(r["mediana_ms"])
    elif r["programa"] == "Q1Threads":
        par[(r["tamanho"], r["threads"])] = float(r["mediana_ms"])

threads = os.environ["THREADS"].split()
print(f"Resumo para {cpu} (tempo mediano em ms, speedup entre parênteses)")
print("tamanho | sequencial | " + " | ".join(f"{t} thread(s)" for t in threads))
for tam in os.environ["TAMANHOS"].split():
    if tam not in seq:
        continue
    s = seq[tam]
    celulas = []
    for t in threads:
        tp = par.get((tam, t))
        celulas.append(f"{tp:.3f} ({s / tp:.2f})" if tp else "-")
    print(f"{tam} | {s:.3f} | " + " | ".join(celulas))
EOF
fi
