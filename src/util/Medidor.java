package util;

import java.util.Arrays;
import java.util.function.LongSupplier;

/**
 * Mede o tempo de uma tarefa de forma padronizada para as versões
 * sequencial e paralela: algumas execuções de aquecimento (descartadas,
 * para a JIT da JVM compilar o código) seguidas de várias execuções medidas.
 */
public class Medidor {
    public static final int AQUECIMENTO = 3;
    public static final int REPETICOES = 5;

    /** Resultado da tarefa e estatísticas dos tempos medidos (em ms). */
    public record Resultado(long valor, double mediaMs, double medianaMs, double minimoMs) {}

    public static Resultado medir(LongSupplier tarefa) {
        long valor = 0;
        for (int i = 0; i < AQUECIMENTO; i++) {
            valor = tarefa.getAsLong();
        }

        double[] tempos = new double[REPETICOES];
        Cronometro cronometro = new Cronometro();
        for (int i = 0; i < REPETICOES; i++) {
            cronometro.iniciar();
            valor = tarefa.getAsLong();
            cronometro.parar();
            tempos[i] = cronometro.getMilissegundos();
        }

        Arrays.sort(tempos);
        double media = Arrays.stream(tempos).average().orElse(0);
        int n = tempos.length;
        double mediana = (n % 2 == 1) ? tempos[n / 2] : (tempos[n / 2 - 1] + tempos[n / 2]) / 2;
        return new Resultado(valor, media, mediana, tempos[0]);
    }

    public static void imprimir(Resultado r) {
        System.out.printf("Tempo médio:   %.3f ms%n", r.mediaMs());
        System.out.printf("Tempo mediano: %.3f ms%n", r.medianaMs());
        System.out.printf("Tempo mínimo:  %.3f ms%n", r.minimoMs());
        System.out.printf("(%d execuções medidas após %d de aquecimento)%n", REPETICOES, AQUECIMENTO);
    }
}
