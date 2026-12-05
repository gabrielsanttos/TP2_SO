package questao2;

import util.Medidor;

import java.util.Arrays;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;

// Uso: java -cp bin questao2.Q2Threads (o programa pergunta os tamanhos e as threads)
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

        // Guarda a ultima matriz calculada, pois o Medidor so devolve um long
        long[][][] saida = new long[1][][];
        // O tempo medido inclui criar, executar e aguardar (join) as threads
        Medidor.Resultado r = Medidor.medir(() -> {
            try {
                saida[0] = multiplicarDinamico(a, b, threads);
                return saida[0][0][0];
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        });
        long[][] c = saida[0];

        // So imprime matrizes pequenas
        if (linhas <= 10 && n <= 10 && colunas <= 10) {
            System.out.println("A = " + Arrays.deepToString(a));
            System.out.println("B = " + Arrays.deepToString(b));
            System.out.println("C = " + Arrays.deepToString(c));
        }
        int usadas = Math.min(threads, linhas);
        System.out.println("Threads utilizadas: " + usadas);
        Medidor.imprimir(r);

        // No CSV, a coluna "resultado" guarda a soma dos elementos de C (calculada fora do tempo)
        Medidor.Resultado registro = new Medidor.Resultado(
                Q2Sequencial.somar(c), r.mediaMs(), r.medianaMs(), r.minimoMs());
        // Matrizes nao quadradas levam as dimensoes junto do nome do programa
        String programa = linhas == n && n == colunas
                ? "Q2Threads" : "Q2Threads " + linhas + "x" + n + "x" + colunas;
        Medidor.salvarCsv("resultados/q2.csv", programa, linhas, usadas, registro);

        // Conferencia: o resultado paralelo tem que ser igual ao sequencial
        System.out.println(Arrays.deepEquals(c, Q2Sequencial.multiplicar(a, b))
                ? "Conferência: resultado igual ao da versão sequencial"
                : "ERRO: resultado difere da versão sequencial");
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