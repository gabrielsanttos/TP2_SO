package util;

import java.io.IOException;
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

    private static final String CABECALHO_CSV =
            "data_hora,programa,tamanho,threads,media_ms,mediana_ms,minimo_ms,resultado,"
            + InfoMaquina.CABECALHO_CSV;

    /**
     * Acrescenta uma linha com a medição e os dados da máquina ao arquivo CSV
     * (criando o arquivo e o cabeçalho se ainda não existirem). O caminho é
     * relativo à pasta de onde o programa foi executado.
     * Para a versão sequencial, use threads = 1.
     */
    public static void salvarCsv(String arquivo, String programa, long tamanho, int threads, Resultado r) {
        String linha = String.join(",",
                RegistroCsv.dataHoraAgora(),
                RegistroCsv.campo(programa),
                String.valueOf(tamanho),
                String.valueOf(threads),
                RegistroCsv.numero(r.mediaMs()),
                RegistroCsv.numero(r.medianaMs()),
                RegistroCsv.numero(r.minimoMs()),
                String.valueOf(r.valor()),
                InfoMaquina.camposCsv());
        try {
            System.out.println("Medição salva em " + RegistroCsv.acrescentar(arquivo, CABECALHO_CSV, linha));
        } catch (IOException e) {
            System.out.println("Aviso: não foi possível salvar em " + arquivo + ": " + e.getMessage());
        }
    }

    public static void imprimir(Resultado r) {
        System.out.printf("Tempo médio:   %.3f ms%n", r.mediaMs());
        System.out.printf("Tempo mediano: %.3f ms%n", r.medianaMs());
        System.out.printf("Tempo mínimo:  %.3f ms%n", r.minimoMs());
        System.out.printf("(%d execuções medidas após %d de aquecimento)%n", REPETICOES, AQUECIMENTO);
    }
}
