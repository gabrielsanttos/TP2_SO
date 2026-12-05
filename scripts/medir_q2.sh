#!/usr/bin/env bash
# Roda as medições da Questão 2 (multiplicação de matrizes) e grava em resultados/q2.csv.
#
# Uso (a partir da raiz do projeto):
#   ./scripts/medir_q2.sh
#
# Tamanhos e threads podem ser trocados por variáveis de ambiente:
#   TAMANHOS="500 1000" THREADS="1 2 4" ./scripts/medir_q2.sh
#
# Dicas para medições confiáveis: feche outros programas, deixe o notebook na
# tomada e não use o computador enquanto o script roda.

set -euo pipefail

TAMANHOS=${TAMANHOS:-"200 500 1000 1500 2000"}
THREADS=${THREADS:-"1 2 4 8 16"}

# Garante que estamos na raiz do projeto (onde fica o README.md e a pasta src/)
cd "$(dirname "$0")/.."
if [ ! -d src/questao2 ]; then
    echo "Erro: não encontrei src/questao2. Rode o script de dentro do projeto." >&2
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
    if ! printf "%s\n%s\n%s\n" "$tam" "$tam" "$tam" | java -cp bin questao2.Q2Sequencial > /dev/null; then
        printf " [FALHOU]"
        falhas=$((falhas + 1))
    fi

    for t in $THREADS; do
        printf ", %s thread(s)" "$t"
        saida=$(printf "%s\n%s\n%s\n%s\n" "$tam" "$tam" "$tam" "$t" | java -cp bin questao2.Q2Threads) || true
        if ! grep -q "Conferência: resultado igual" <<< "$saida"; then
            printf " [CONFERÊNCIA FALHOU]"
            falhas=$((falhas + 1))
        fi
    done
    echo
done

echo
echo "Resultados gravados em resultados/q2.csv"
if [ "$falhas" -gt 0 ]; then
    echo "ATENÇÃO: $falhas execução(ões) falharam; veja as mensagens acima." >&2
fi

# Resumo com o speedup (precisa de python3; se não houver, o CSV já está salvo)
if command -v python3 > /dev/null; then
    echo
    TAMANHOS="$TAMANHOS" THREADS="$THREADS" python3 - <<'EOF'
import csv, os

linhas = list(csv.DictReader(open("resultados/q2.csv", encoding="utf-8")))
if not linhas:
    raise SystemExit
# Considera só esta máquina (a CPU da última linha gravada) e a medição mais recente de cada caso
cpu = linhas[-1]["cpu"]
seq, par = {}, {}
for r in linhas:
    if r["cpu"] != cpu:
        continue
    if r["programa"] == "Q2Sequencial":
        seq[r["tamanho"]] = float(r["mediana_ms"])
    elif r["programa"] == "Q2Threads":
        par[(r["tamanho"], r["threads"])] = float(r["mediana_ms"])

tamanhos = os.environ["TAMANHOS"].split()
threads = os.environ["THREADS"].split()
print(f"Resumo para {cpu} (tempo mediano em ms, speedup entre parênteses)")
print("tamanho | sequencial | " + " | ".join(f"{t} thread(s)" for t in threads))
for tam in tamanhos:
    if tam not in seq:
        continue
    s = seq[tam]
    celulas = []
    for t in threads:
        # Q2Threads registra as threads realmente usadas (nunca mais que as linhas)
        tp = par.get((tam, str(min(int(t), int(tam)))))
        celulas.append(f"{tp:.1f} ({s / tp:.2f})" if tp else "-")
    print(f"{tam} | {s:.1f} | " + " | ".join(celulas))
EOF
fi
