# Trabalho Prático 2 - Sistemas Operacionais

Trabalho prático 2 da disciplina de Sistemas Operacionais (2026/2). Este reposiitório envolve a implementação de programas utilizando threads para a resolução de duas questões: uma que envolve o cálculo do produto escalar entre dois vetores (Questão 1) e outra para realização de multiplicação de matrizes (Questão 2). Além disso, há a simulação de um navegador web (Questão 3). Ambas as questões possuem duas versões, uma com programação sequencial e outra utilizando threads. 

O objetivo do trabalho é demonstrar as vantagens da utilização de Threads e os ganhos de desempenho proporcionados.

## Estrutura

```text
TP2_SO/
├── README.md
├── src/
│   ├── questao1
│   |   ├── q1Seq.java
│   |   └── q1Threads.java
│   ├── questao2
│   |   ├── q2Seq.java
│   |   └── q2Threads.java
|   ├── questao3
|   |   ├── navegadorSeq.java
|   |   └── navegadorThreads.java   
├── bin/
|   └──  # arquivos compilados
└── docs/
    └── tp2_relatório.pdf

```

Para compilar um questão específica:

```sh
mkdir -p bin
javac -d bin src/util/Cronometro.java src/util/ProdutoEscalar.java src/questao1/*.java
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

### Questao 3: navegador web simulado

As duas versoes permitem abrir paginas individuais ou lotes de paginas,
consultar o estado das abas e fecha-las. O carregamento e simulado no
terminal, em etapas, sem acessar a internet. A versao sequencial carrega
cada pagina antes de voltar ao menu; a versao com threads recebe o numero
de workers na inicializacao, agenda o lote e permite acompanhar os estados
enquanto as paginas sao carregadas concorrentemente. O atraso por etapa e
configuravel nas duas versoes para facilitar a demonstracao.


