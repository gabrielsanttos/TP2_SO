package questao2;

import java.util.Random;

public class Q2Sequencial {

    public static void main(String[] args) {
        int linhas = 3;
        int colunas = 4;

        int[][] a = criarMatriz(linhas, colunas);
        int[][] b = criarMatriz(colunas, linhas);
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

}