# Trabalho Prático 2 - Sistemas Operacionais

Trabalho prático 2 da disciplina de Sistemas Operacionais (2026/2). Este repositório envolve a implementação de programas utilizando threads para a resolução de duas questões: uma que envolve o cálculo do produto escalar entre dois vetores (Questão 1) e outra para realização de multiplicação de matrizes (Questão 2). Além disso, há a simulação de um navegador web (Questão 3). Todas as questões possuem duas versões, uma com programação sequencial e outra utilizando threads. 

O objetivo do trabalho é demonstrar as vantagens da utilização de Threads e os ganhos de desempenho proporcionados.

## Estrutura

```text
TP2_SO/
├── README.md
├── src/
│   ├── questao1/
│   │   ├── Q1Sequencial.java
│   │   └── Q1Threads.java
│   ├── questao2/
│   │   ├── Q2Sequencial.java
│   │   └── Q2Threads.java
│   ├── questao3/
│   │   ├── NavegadorSequencial.java   # inicia a interface no modo sequencial
│   │   ├── NavegadorThreads.java      # inicia a interface no modo com threads
│   │   ├── NavegadorInterface.java    # janela Swing usada pelos dois modos
│   │   ├── NavegadorSimulado.java     # aba, carregamento simulado e CSV dos lotes
│   │   └── MedirLote.java             # mede um lote pelo terminal (usado pelo script)
│   └── util/
│       ├── Cronometro.java      # mede tempo com System.nanoTime()
│       ├── InfoMaquina.java     # CPU, núcleos, memória, SO e versão do Java
│       ├── Medidor.java         # aquecimento + repetições (média, mediana, mínimo)
│       ├── RegistroCsv.java     # gravação dos resultados em CSV
│       └── ProdutoEscalar.java  # vetores e produto escalar sequencial/paralelo
├── docs/
│   └── TP2_SO_Relatorio.tex     # relatório do trabalho
├── scripts/                     # scripts de medição (medir_q1.sh, medir_q2.sh, medir_q3.sh)
├── resultados/                  # CSVs gerados pelas execuções
└── bin/                         # arquivos compilados
```

Para compilar uma questão específica:

```sh
mkdir -p bin
javac -d bin src/util/*.java src/questao1/*.java
javac -d bin src/util/*.java src/questao2/*.java
javac -d bin src/util/*.java src/questao3/*.java
```

Para compilar todos os arquivos:
```sh
mkdir -p bin
javac -d bin $(find src -name '*.java')
```

Para executar os programas
```sh
java -cp bin questao1.Q1Sequencial
java -cp bin questao1.Q1Threads
java -cp bin questao2.Q2Sequencial
java -cp bin questao2.Q2Threads
java -cp bin questao3.NavegadorSequencial
java -cp bin questao3.NavegadorThreads
```

## Scripts de medição

Cada questão tem um script que compila o projeto, roda as duas versões com vários tamanhos e quantidades de threads e grava os resultados no CSV da questão, em `resultados/`. Os scripts funcionam no Linux, no macOS, no WSL ou no Git Bash, e podem ser chamados de qualquer pasta, porque vão sozinhos para a raiz do projeto. Os resumos com speedup no final precisam de `python3`; sem ele, os CSVs são gravados do mesmo jeito.

```sh
./scripts/medir_q1.sh   # produto escalar
./scripts/medir_q2.sh   # multiplicação de matrizes
./scripts/medir_q3.sh   # navegador simulado
```

| Script | Padrão | Variáveis para alterar |
|---|---|---|
| `medir_q1.sh` | vetores de 1.000 a 100.000.000 elementos; 1, 2, 4, 8 e 16 threads | `TAMANHOS`, `THREADS`, `JAVA_OPTS` |
| `medir_q2.sh` | matrizes de 200 a 2000; 1, 2, 4, 8 e 16 threads | `TAMANHOS`, `THREADS` |
| `medir_q3.sh` | lote de 12 páginas, 100 ms por etapa; 1, 2, 3, 4, 6, 12 e 16 threads | `PAGINAS`, `ATRASO`, `THREADS` |

Exemplo: `TAMANHOS="500 1000" THREADS="1 2 4" ./scripts/medir_q2.sh`.

Na Q1, o maior tamanho usa cerca de 800 MB de memória. Se faltar memória, aumente o limite da JVM (`JAVA_OPTS="-Xmx2g" ./scripts/medir_q1.sh`) ou tire esse tamanho da lista.

Para medições confiáveis, feche outros programas, deixe o notebook na tomada e não use o computador enquanto o script roda. Depois, façam commit do CSV para juntar as medições de todas as máquinas.

## Questão 1 — Produto escalar

Os dois programas leem a quantidade de elementos dos vetores (e, no `Q1Threads`, a quantidade de threads). Entradas inválidas (zero, negativos ou texto) são recusadas e pedidas novamente.

- **Vetores:** `int[]` com valores aleatórios entre 0 e 999, gerados com sementes fixas (`SEMENTE_VETOR1` e `SEMENTE_VETOR2`). Assim, as duas versões calculam sobre exatamente os mesmos dados.
- **Versão paralela:** os vetores são divididos em faixas contíguas, uma por thread, e a última thread também pega o resto da divisão. Cada thread grava o seu resultado parcial na própria posição de um vetor `long[]`, então não há condição de corrida. A thread principal espera todas com `join()` e soma os parciais.
- **Conferência:** no fim, o `Q1Threads` compara o seu resultado com o da versão sequencial e avisa se forem diferentes.
- **Medição (`util/Medidor`):** 3 execuções de aquecimento da JVM, que são descartadas, seguidas de 5 execuções medidas. O programa mostra a média, a mediana e o mínimo. Na versão paralela, o tempo inclui criar, executar e esperar as threads.
- **Registro em CSV:** cada execução acrescenta uma linha em `resultados/q1.csv`. O arquivo é criado com o cabeçalho na primeira vez. Cada linha tem a data e hora, o programa, o tamanho do vetor, as threads (1 na versão sequencial), a média, a mediana e o mínimo em ms, o resultado e os dados da máquina: modelo da CPU, núcleos lógicos, memória máxima da JVM, sistema operacional e versão do Java. Os números usam ponto como separador decimal. O caminho é relativo à pasta de onde o programa é executado, então rode a partir da raiz do projeto. O modelo da CPU é lido de `/proc/cpuinfo` no Linux, da variável `PROCESSOR_IDENTIFIER` no Windows e do `sysctl` no macOS.

### Resultados preliminares

Máquina: AMD Ryzen 7 7735HS (8 núcleos / 16 threads), 7 GB de RAM, OpenJDK 25. Vetores de 100.000.000 de elementos, tempo mediano.

| Versão     | Tempo (ms) | Speedup (Ts/Tp) |
|------------|-----------:|----------------:|
| Sequencial |       31,8 |            1,00 |
| 2 threads  |       38,0 |            0,84 |
| 4 threads  |       25,9 |            1,23 |
| 8 threads  |       30,6 |            1,04 |
| 16 threads |       29,5 |            1,08 |

O speedup é baixo porque o produto escalar faz apenas uma multiplicação e uma soma para cada par de elementos lido. O gargalo é a largura de banda da memória, não a CPU: com poucas threads a memória já está saturada, e mais threads não aceleram o cálculo. Faltam medir outros tamanhos de vetor e pelo menos mais duas máquinas, como pede o enunciado.

## Questão 2 — Multiplicação de matrizes

Os dois programas leem as dimensões: linhas de A, colunas de A (que são as linhas de B) e colunas de B. O `Q2Threads` também lê a quantidade de threads. As matrizes são geradas com valores entre 1 e 1000 e sementes fixas, então as duas versões multiplicam exatamente os mesmos dados. Matrizes de até 10×10 são impressas na tela. Entradas inválidas (zero, negativos ou texto) são recusadas e pedidas novamente.

- **Cálculo:** cada linha de C é calculada por `multiplicarLinha`, que as duas versões compartilham. Os laços seguem a ordem i-k-j, que percorre B e C linha a linha e aproveita melhor a memória cache. O resultado C é `long[][]`, então os produtos são acumulados sem estouro.
- **Versão paralela (divisão dinâmica):** as threads pegam blocos de até 8 linhas de C de um contador compartilhado (`AtomicInteger.getAndAdd`). Quando uma thread termina um bloco, pega o próximo livre. Assim, uma thread mais rápida faz mais trabalho e nenhuma fica parada esperando as outras. Cada linha de C é escrita por uma única thread, então não há condição de corrida. Em matrizes pequenas o bloco diminui para que todas as threads tenham trabalho, e nunca são criadas mais threads do que linhas.
- **Conferência:** no fim, o `Q2Threads` compara a matriz C com a da versão sequencial e avisa se forem diferentes.
- **Medição e CSV:** usa o mesmo `Medidor` da Q1, com 3 execuções de aquecimento e 5 medidas. Na versão paralela, o tempo inclui criar e esperar as threads. Cada execução acrescenta uma linha em `resultados/q2.csv`:
  - `tamanho` é o número de linhas de A;
  - `threads` é o número de threads realmente usadas;
  - `resultado` é a soma de todos os elementos de C, calculada fora do tempo medido. Ela deve ser igual nas duas versões;
  - em matrizes não quadradas, as dimensões vão junto do nome do programa (por exemplo, `Q2Threads 100x200x300`).

Para medir na sua máquina, use `./scripts/medir_q2.sh` (veja [Scripts de medição](#scripts-de-medição)).

### Resultados preliminares

Matrizes quadradas, tempo mediano em ms, com o speedup (Ts/Tp) entre parênteses.

**AMD Ryzen 7 7735HS (8 núcleos / 16 threads), medido com `medir_q2.sh`:**

| Tamanho | Sequencial | 1 thread | 2 threads | 4 threads | 8 threads | 16 threads |
|---|---:|---:|---:|---:|---:|---:|
| 200 | 1,6 | 2,3 (0,69) | 1,2 (1,38) | 0,8 (2,01) | 0,7 (2,33) | 1,0 (1,61) |
| 500 | 23,2 | 25,5 (0,91) | 13,8 (1,69) | 8,0 (2,91) | 5,1 (4,58) | 5,0 (4,67) |
| 1000 | 221,6 | 209,9 (1,06) | 103,6 (2,14) | 56,3 (3,94) | 31,9 (6,95) | 30,0 (7,38) |
| 1500 | 813,6 | 797,2 (1,02) | 407,9 (1,99) | 224,8 (3,62) | 122,3 (6,65) | 109,1 (7,46) |
| 2000 | 2.641,5 | 2.620,6 (1,01) | 1.318,5 (2,00) | 718,5 (3,68) | 412,2 (6,41) | 296,5 (8,91) |

**Intel Core i7-5557U (2 núcleos / 4 threads), apenas 1000×1000:**

| Versão     | Tempo (ms) | Speedup (Ts/Tp) |
|------------|-----------:|----------------:|
| Sequencial |        732 |            1,00 |
| 4 threads  |        233 |            3,14 |

Ao contrário da Q1, a multiplicação de matrizes faz muitas contas para cada dado lido da memória, e o processador vira o gargalo. Por isso, nas matrizes grandes, o speedup cresce quase na proporção do número de threads até chegar ao número de núcleos físicos.

- **Matrizes pequenas (200):** o custo de criar as threads pesa mais que o cálculo. Com 1 thread o programa fica mais lento que o sequencial, e com 16 threads fica mais lento do que com 8.
- **Acima de 8 threads:** os dois threads de hardware de cada núcleo dividem as mesmas unidades de cálculo, e o ganho é pequeno. A exceção é a matriz de 2000, que ultrapassa os 8 núcleos (8,91): enquanto um thread de hardware espera um dado da memória, o outro calcula.

A medição no i7-5557U precisa ser repetida. Um speedup de 3,14 em apenas 2 núcleos físicos é improvável. Os tempos do sequencial também variaram muito (média de 718 ms e mínimo de 589 ms), o que sugere interferência durante a execução. Pelo tempo mínimo, o speedup seria 2,58.

## Questão 3 — Navegador de internet simulado

As duas versões abrem a mesma janela (Swing), com uma aba para cada página e um painel "Atividade e threads" que mostra qual thread executou cada etapa. As mesmas mensagens também são impressas no terminal. Cada página passa por três etapas simuladas com `Thread.sleep`: resolver o endereço, baixar o HTML e os recursos, e renderizar. O tempo de cada etapa é configurável. Não há acesso real à internet.

| | `NavegadorSequencial` | `NavegadorThreads` |
|---|---|---|
| Quem carrega as páginas | A própria thread da interface (`AWT-EventQueue-0`) | Um pool de threads (`Navegador-1`, `Navegador-2`, …) |
| Interface durante o carregamento | **Congela**: cliques e digitação só são atendidos quando o carregamento termina | Continua respondendo |
| Várias páginas | Uma por vez | Até N ao mesmo tempo; as demais ficam "NA FILA" |
| Cancelar carregamento | Impossível, porque a janela não responde | Botão "Cancelar carregamento", que interrompe a thread ou retira a página da fila |
| Número de threads | 1 | Escolhido na tela; pode ser alterado durante a execução |

Na versão sequencial, a janela é redesenhada à força (`paintImmediately`) a cada etapa, só para que o progresso apareça. Ela continua sem processar nenhum evento. Cliques feitos durante o congelamento ficam na fila e são executados quando o carregamento termina, como num programa travado de verdade.

Na versão com threads, uma linha de status mostra o tamanho do pool, quantas threads estão ocupadas e quantas páginas esperam na fila. A interface só é alterada pela thread da interface: as threads do pool enviam as atualizações com `SwingUtilities.invokeLater`.

### Medição de desempenho

Há duas formas de medir. Ambas usam o mesmo carregamento simulado (`NavegadorSimulado.carregarPagina`) e gravam em `resultados/q3.csv`.

- **Na janela:** o botão "Abrir lote (medir tempo)", descrito abaixo. As linhas do CSV ficam com o programa `NavegadorSequencial` ou `NavegadorThreads`.
- **Pelo terminal:** o `questao3.MedirLote`, usado pelo `./scripts/medir_q3.sh`. Ele carrega o lote sem abrir a janela: num laço na thread principal (sequencial) ou num pool de N threads, como a janela. As linhas ficam com o programa `MedirLote-sequencial` ou `MedirLote-threads`. Exemplo: `java -cp bin questao3.MedirLote threads 12 100 4` (modo, páginas, atraso em ms, threads).

O botão **"Abrir lote (medir tempo)"** abre N páginas de uma vez e mede o tempo até todas terminarem. Ao final, o programa mostra o tempo que o lote levaria carregando uma página por vez (páginas × 3 etapas × atraso) e o speedup estimado. Cada lote acrescenta uma linha em `resultados/q3.csv`, com as mesmas colunas de dados da máquina da Q1, mais:

- `nao_concluidas`: páginas canceladas ou com erro no lote;
- `pool_alterado`: `true` se o número de threads mudou durante o lote.

Nesses dois casos o tempo não é comparável e deve ser descartado.

Exemplo: lote de 6 páginas com 200 ms por etapa.

| Versão | Threads | Tempo (ms) | Uma por vez (ms) | Speedup |
|---|---:|---:|---:|---:|
| Sequencial (3 páginas) | 1 | 1.844 | 1.800 | 0,98 |
| Com threads | 3 | 1.211 | 3.600 | 2,97 |

Como as etapas são esperas (`sleep`) e não cálculo, o speedup fica próximo do número de threads, até o número de páginas. Diferente da Q1, aqui o número de núcleos da CPU quase não influencia, porque as threads passam a maior parte do tempo esperando, como num download real.