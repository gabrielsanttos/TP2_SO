package questao2;

import util.Medidor;

import java.util.Arrays;
import java.util.Random;
import java.util.Scanner;

// Uso: java -cp bin questao2.Q2Sequencial (o programa pergunta os tamanhos)
public class Q2Sequencial {

    public static void main(String[] args) {
        Scanner teclado = new Scanner(System.in);
        int linhas = lerTamanho(teclado, "Linhas de A: ");
        int n = lerTamanho(teclado, "Colunas de A (= linhas de B): ");
        int colunas = lerTamanho(teclado, "Colunas de B: ");

        int[][] a = criarMatriz(linhas, n, 1);
        int[][] b = criarMatriz(n, colunas, 2);

        // Guarda a ultima matriz calculada, pois o Medidor so devolve um long
        long[][][] saida = new long[1][][];
        Medidor.Resultado r = Medidor.medir(() -> {
            saida[0] = multiplicar(a, b);
            return saida[0][0][0];
        });
        long[][] c = saida[0];

        // So imprime matrizes pequenas
        if (linhas <= 10 && n <= 10 && colunas <= 10) {
            System.out.println("A = " + Arrays.deepToString(a));
            System.out.println("B = " + Arrays.deepToString(b));
            System.out.println("C = " + Arrays.deepToString(c));
        }
        Medidor.imprimir(r);

        // No CSV, a coluna "resultado" guarda a soma dos elementos de C (calculada fora do tempo)
        Medidor.Resultado registro = new Medidor.Resultado(
                somar(c), r.mediaMs(), r.medianaMs(), r.minimoMs());
        // Matrizes nao quadradas levam as dimensoes junto do nome do programa
        String programa = linhas == n && n == colunas
                ? "Q2Sequencial" : "Q2Sequencial " + linhas + "x" + n + "x" + colunas;
        Medidor.salvarCsv("resultados/q2.csv", programa, linhas, 1, registro);
    }

    // Repete a pergunta ate receber um numero inteiro maior que zero
    static int lerTamanho(Scanner teclado, String pergunta) {
        while (true) {
            System.out.print(pergunta);
            String texto = teclado.nextLine().trim();
            try {
                int valor = Integer.parseInt(texto);
                if (valor > 0) {
                    return valor;
                }
            } catch (NumberFormatException e) {
                // cai na mensagem abaixo
            }
            System.out.println("Digite um numero inteiro maior que zero.");
        }
    }

    // Cria matriz com valores aleatorios entre 1 e 1000
    // A semente fixa faz todas as execucoes usarem os mesmos dados
    static int[][] criarMatriz(int linhas, int colunas, long semente) {
        Random random = new Random(semente);
        int[][] matriz = new int[linhas][colunas];

        for (int i = 0; i < linhas; i++) {
            for (int j = 0; j < colunas; j++) {
                matriz[i][j] = random.nextInt(1000) + 1;
            }
        }

        return matriz;
    }

    // Multiplica a por b
    static long[][] multiplicar(int[][] a, int[][] b) {
        long[][] c = new long[a.length][b[0].length];
        multiplicarLinhas(a, b, c, 0, a.length);
        return c;
    }

    // Calcula as linhas [inicio, fim) de C. Usado tambem pela versao paralela
    static void multiplicarLinhas(int[][] a, int[][] b, long[][] c, int inicio, int fim) {
        for (int i = inicio; i < fim; i++) {
            multiplicarLinha(a[i], b, c[i]);
        }
    }

    // Calcula uma linha de C. Ordem k-j: percorre B e C linha a linha, aproveitando melhor a cache
    // Em um metodo proprio, a JIT otimiza este laco igualmente nas duas versoes
    static void multiplicarLinha(int[] linhaA, int[][] b, long[] linhaC) {
        int colunas = linhaC.length;

        for (int k = 0; k < b.length; k++) {
            long valorA = linhaA[k];
            int[] linhaB = b[k];
            for (int j = 0; j < colunas; j++) {
                linhaC[j] += valorA * linhaB[j];
            }
        }
    }

    // Soma todos os elementos, para registrar um resumo do resultado
    static long somar(long[][] matriz) {
        long soma = 0;
        for (long[] linha : matriz) {
            for (long valor : linha) {
                soma += valor;
            }
        }
        return soma;
    }
}
