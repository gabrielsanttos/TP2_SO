package questao2;

import java.util.Random;

public class Q2Sequencial {

    public static void main(String[] args) {
        int linhas = 3;
        int colunas = 4;

        int[][] a = criarMatriz(linhas, colunas);
        int[][] b = criarMatriz(colunas, linhas);

        long[][] c = multiplicar(a, b);

        System.out.println("A = " + java.util.Arrays.deepToString(a));
        System.out.println("B = " + java.util.Arrays.deepToString(b));
        System.out.println("C = " + java.util.Arrays.deepToString(c));
    }


    // Cria matriz e completa com valores aleatorios
    static int[][] criarMatriz(int linhas, int colunas) {
        Random random = new Random();
        int[][] matriz = new int[linhas][colunas];

        for (int i = 0; i < linhas; i++) {
            for (int j = 0; j < colunas; j++) {
                matriz[i][j] = random.nextInt(1000) + 1;
            }
        }

        return matriz;
    }

    // Multiplica mA por mB
    static long[][] multiplicar(int[][] a, int[][] b) {
        int linhas = a.length;
        int colunas = b[0].length;
        int n = b.length; // igual a a[0].length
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