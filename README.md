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
│   │   ├── NavegadorSequencial.java
│   │   └── NavegadorThreads.java
│   └── util/
│       ├── Cronometro.java      # mede tempo com System.nanoTime()
│       ├── InfoMaquina.java     # CPU, núcleos, memória, SO e versão do Java
│       ├── Medidor.java         # aquecimento + repetições (média, mediana, mínimo)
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
javac -d bin src/util/Cronometro.java src/questao2/*.java
javac -d bin src/questao3/*.java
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
