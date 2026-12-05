package questao2;

import util.Cronometro;

import java.util.Arrays;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;

// Uso: java -cp out questao2.Q2Threads (o programa pergunta os tamanhos e as threads)
public class Q2Threads {

    // Quantidade de linhas que cada thread pega por vez na divisao dinamica
    static final int BLOCO = 8;

    public static void main(String[] args) throws InterruptedException {
        Scanner teclado = new Scanner(System.in);
        int linhas = Q2Sequencial.lerTamanho(teclado, "Linhas de A: ");
        int n = Q2Sequencial.lerTamanho(teclado, "Colunas de A (= linhas de B): ");
        int colunas = Q2Sequencial.lerTamanho(teclado, "Colunas de B: ");
        System.out.println("CPUs logicas deste computador: " + Runtime.getRuntime().availableProcessors());
        int threads = Q2Sequencial.lerTamanho(teclado, "Quantidade de threads: ");

        int[][] a = Q2Sequencial.criarMatriz(linhas, n, 1);
        int[][] b = Q2Sequencial.criarMatriz(n, colunas, 2);

        Cronometro cronometro = new Cronometro();
        cronometro.iniciar();
        long[][] c = multiplicarDinamico(a, b, threads);
        cronometro.parar();

        if (linhas <= 10 && n <= 10 && colunas <= 10) {
            System.out.println("A = " + Arrays.deepToString(a));
            System.out.println("B = " + Arrays.deepToString(b));
            System.out.println("C = " + Arrays.deepToString(c));
        }
        System.out.printf("Tempo paralelo (%d threads): %.3f ms%n", Math.min(threads, linhas), cronometro.getMilissegundos());
    }

   
    // Divisao dinamica: ao terminar um bloco, a thread pega o proximo livre
    // Equilibra a carga quando os nucleos tem velocidades diferentes
    static long[][] multiplicarDinamico(int[][] a, int[][] b, int threads) throws InterruptedException {
        int linhas = a.length;
        long[][] c = new long[linhas][b[0].length];
        int total = Math.min(threads, linhas);
        Thread[] trabalhadores = new Thread[total];
        AtomicInteger proxima = new AtomicInteger(0);
        // Em matrizes pequenas o bloco diminui para que todas as threads trabalhem
        int bloco = Math.max(1, Math.min(BLOCO, linhas / (total * 4)));

        for (int t = 0; t < total; t++) {
            trabalhadores[t] = new Thread(() -> {
                int de;
                // getAndAdd e atomico: duas threads nunca recebem o mesmo bloco
                while ((de = proxima.getAndAdd(bloco)) < linhas) {
                    Q2Sequencial.multiplicarLinhas(a, b, c, de, Math.min(de + bloco, linhas));
                }
            });
            trabalhadores[t].start();
        }

        for (Thread t : trabalhadores) {
            t.join();
        }
        return c;
    }
}