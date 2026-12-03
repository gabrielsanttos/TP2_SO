# Trabalho Prático 2 - Sistemas Operacionais

Trabalho prático 2 da disciplina de Sistemas Operacionais (2026/2). Este reposiitório envolve a implementação de programas utilizando threads para a resolução de duas questões: uma que envolve o cálculo do produto escalar entre dois vetores (Questão 1) e outra para realização de multiplicação de matrizes (Questão 2). Além disso, há a simulação de um navegador web (Questão 3). Ambas as questões possuem duas versões, uma com programação sequencial e outra utilizando threads. 

O objetivo do trabalho é demonstrar as vantagens da utilização de Threads e os ganhos de desempenho proporcionados.

## Estrutura

```text
TP2_SO/
├── README.md
├── src/
│   ├── questao1
│   |   ├── q1_seq.java
│   |   └── q1_threads.java
│   ├── questao2
│   |   ├── q2_seq.java
│   |   └── q2_threads.java
|   ├── questao3
|   |   ├── navegador_seq.java
|   |   └── navegador_threads.java   
├── bin/
|   └──  # arquivos compilados
└── docs/
    └── tp2_relatório.pdf

```

Para compilar um questão específica:

```sh
mkdir -p bin
javac -d bin src/questao1/*.java
javac -d bin src/questao2/*.java
javac -d bin src/questao3/*.java
```

Para compilar todos os arquivos:
```sh
mkdir -p bin
javac -d bin $(find src -name '*.java')
```

Para executar os programas
```sh
java -cp bin questao1.q1_seq
java -cp bin questao1.q1_threads
java -cp bin questao2.q2_seq
java -cp bin questao2.q2_threads
java -cp bin questao3.navegador_seq
java -cp bin questao3.navegador_threads

```


