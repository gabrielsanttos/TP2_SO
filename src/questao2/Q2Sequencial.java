package questao2;

import util.Cronometro;

import java.util.Arrays;
import java.util.Random;
import java.util.Scanner;

// Uso: java -cp out questao2.Q2Sequencial (o programa pergunta os tamanhos)
public class Q2Sequencial {

    public static void main(String[] args) {
        Scanner teclado = new Scanner(System.in);
        int linhas = lerTamanho(teclado, "Linhas de A: ");
        int n = lerTamanho(teclado, "Colunas de A (= linhas de B): ");
        int colunas = lerTamanho(teclado, "Colunas de B: ");

        int[][] a = criarMatriz(linhas, n, 1);
        int[][] b = criarMatriz(n, colunas, 2);

        Cronometro cronometro = new Cronometro();
        cronometro.iniciar();
        long[][] c = multiplicar(a, b);
        cronometro.parar();

        // So imprime matrizes pequenas
        if (linhas <= 10 && n <= 10 && colunas <= 10) {
            System.out.println("A = " + Arrays.deepToString(a));
            System.out.println("B = " + Arrays.deepToString(b));
            System.out.println("C = " + Arrays.deepToString(c));
        }
        System.out.printf("Tempo sequencial: %.3f ms%n", cronometro.getMilissegundos());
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
            System.out.println("Digite um numero inteiro maior que zero ");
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

    // Calcula as linhas [inicio, fim) de C.
    // Ordem i-k-j: percorre B e C linha a linha, aproveitando melhor a cache
    static void multiplicarLinhas(int[][] a, int[][] b, long[][] c, int inicio, int fim) {
        int n = b.length; // igual a a[0].length
        int colunas = b[0].length;

        for (int i = inicio; i < fim; i++) {
            long[] linhaC = c[i];
            for (int k = 0; k < n; k++) {
                long valorA = a[i][k];
                int[] linhaB = b[k];
                for (int j = 0; j < colunas; j++) {
                    linhaC[j] += valorA * linhaB[j];
                }
            }
        }
    }

    // Versao original (ordem i-j-k), mantida apenas para comparacao
    static long[][] multiplicarIJK(int[][] a, int[][] b) {
        int linhas = a.length;
        int colunas = b[0].length;
        int n = b.length;
        long[][] c = new long[linhas][colunas];

        for (int i = 0; i < linhas; i++) {
            for (int j = 0; j < colunas; j++) {
                for (int k = 0; k < n; k++) {
                    c[i][j] += (long) a[i][k] * b[k][j];
                }
            }
        }

        return c;
    }
}