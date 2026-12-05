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
│   │   └── NavegadorSimulado.java     # aba e carregamento simulado de páginas
│   └── util/
│       ├── Cronometro.java      # mede tempo com System.nanoTime()
│       ├── InfoMaquina.java     # CPU, núcleos, memória, SO e versão do Java
│       ├── Medidor.java         # aquecimento + repetições (média, mediana, mínimo)
│       ├── RegistroCsv.java     # gravação dos resultados em CSV
│       └── ProdutoEscalar.java  # vetores e produto escalar sequencial/paralelo
├── docs/
│   └── TP2_SO_Relatorio.tex     # relatório do trabalho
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

Os dois programas leem as linhas de A, as colunas de A (iguais às linhas de B) e as colunas de B (no `Q2Threads`, também a quantidade de threads). Entradas inválidas (zero, negativos ou texto) são recusadas e pedidas novamente.

- **Matrizes:** `int[][]` com valores aleatórios entre 1 e 1000, gerados com sementes fixas; o resultado é `long[][]`. Matrizes com todas as dimensões até 10 são impressas.
- **Algoritmo:** ordem i-k-j, que percorre B e C linha a linha e aproveita melhor a cache. As duas versões usam o mesmo método para calcular cada linha.
- **Versão paralela:** as threads pegam blocos de até 8 linhas de C por meio de um `AtomicInteger`; ao terminar um bloco, cada uma pega o próximo. Cada linha é escrita por uma só thread, e a principal espera todas com `join()`. Não são criadas mais threads do que linhas.
- **Conferência:** no fim, o `Q2Threads` compara a matriz com a da versão sequencial e avisa se forem diferentes.
- **Medição (`util/Medidor`):** 3 execuções de aquecimento, descartadas, seguidas de 5 medidas (média, mediana e mínimo). Na versão paralela, o tempo inclui criar, executar e esperar as threads.
- **Registro em CSV:** cada execução acrescenta uma linha em `resultados/q2.csv`. A coluna `tamanho` guarda as linhas de A e a coluna `resultado`, a soma dos elementos de C. Em matrizes não quadradas, as dimensões vão junto do nome do programa.

### Resultados preliminares

Máquina com 4 CPUs lógicas. Matrizes 1000 x 1000, tempo mediano.

| Versão     | Tempo (ms) | Speedup (Ts/Tp) |
|------------|-----------:|----------------:|
| Sequencial |      732,0 |            1,00 |
| 4 threads  |      233,1 |            3,14 |

A versão sequencial oscilou (mínimo de 589,5 ms), então a medição deve ser repetida. Faltam outros tamanhos e quantidades de threads e pelo menos mais duas máquinas.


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