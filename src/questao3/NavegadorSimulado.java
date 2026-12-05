package questao3;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import util.InfoMaquina;
import util.RegistroCsv;

/**
 * Núcleo da simulação, comum às versões sequencial e com threads:
 * o modelo de aba e o carregamento simulado de uma página.
 */
final class NavegadorSimulado {
    static final String[] ETAPAS = {
        "Resolvendo endereço",
        "Baixando HTML e recursos",
        "Renderizando página"
    };

    static final String NA_FILA = "NA FILA";
    static final String CARREGANDO = "CARREGANDO";
    static final String CONCLUIDA = "CONCLUIDA";
    static final String CANCELADA = "CANCELADA";
    static final String ERRO = "ERRO";

    static final String ARQUIVO_CSV = "resultados/q3.csv";
    static final String CABECALHO_CSV =
            "data_hora,programa,paginas,threads,atraso_ms,tempo_ms,"
            + "tempo_sequencial_esperado_ms,speedup_estimado,nao_concluidas,pool_alterado,"
            + InfoMaquina.CABECALHO_CSV;

    /** Recebe cada mudança de estado do carregamento (para atualizar a interface). */
    interface Atualizador {
        void atualizar(String estado, String mensagem);
    }

    static final class Aba {
        final int id;
        final String url;
        // volatile: escrito pelas threads do pool e lido pela thread da interface
        volatile String estado = NA_FILA;
        // garante que o fim do carregamento seja contabilizado uma única vez
        final AtomicBoolean finalizada = new AtomicBoolean(false);

        Aba(int id, String url) {
            this.id = id;
            this.url = url;
        }

        boolean emAndamento() {
            return NA_FILA.equals(estado) || estado.startsWith(CARREGANDO);
        }
    }

    private NavegadorSimulado() {
    }

    /**
     * Simula o carregamento: cada etapa "demora" atrasoMs (Thread.sleep).
     * Roda na thread que chamar o método: uma thread do pool na versão
     * paralela, ou a própria thread da interface na versão sequencial.
     */
    static void carregarPagina(Aba aba, int atrasoMs, Atualizador atualizador)
            throws InterruptedException {
        String thread = Thread.currentThread().getName();
        atualizar(aba, CARREGANDO, "Iniciando em " + thread + ": " + aba.url, atualizador);
        for (String etapa : ETAPAS) {
            atualizar(aba, CARREGANDO + " - " + etapa,
                    etapa + " (thread: " + thread + ")", atualizador);
            Thread.sleep(atrasoMs);
        }
        atualizar(aba, CONCLUIDA, "Página carregada em " + thread + ": " + aba.url, atualizador);
    }

    /** Muda o estado da aba, imprime no terminal e avisa a interface. */
    static void atualizar(Aba aba, String estado, String mensagem, Atualizador atualizador) {
        aba.estado = estado;
        imprimir("[Aba " + aba.id + "][" + Thread.currentThread().getName() + "] " + mensagem);
        atualizador.atualizar(estado, mensagem);
    }

    static void imprimir(String mensagem) {
        System.out.println(mensagem);
    }

    static String normalizarUrl(String entrada) {
        if (entrada.startsWith("http://") || entrada.startsWith("https://")) {
            return entrada;
        }
        return "https://" + entrada;
    }

    static String urlDoLote(int lote, int pagina) {
        return "https://lote" + lote + "-pagina" + pagina + ".exemplo.com.br";
    }

    /** Tempo que um lote levaria carregando uma página por vez, sem custos extras. */
    static long tempoSequencialEsperadoMs(int paginas, int atrasoMs) {
        return (long) paginas * ETAPAS.length * atrasoMs;
    }

    /**
     * Grava o resultado de um lote em resultados/q3.csv e devolve as linhas de
     * resumo para mostrar ao usuário. Usado pela janela e pelo MedirLote.
     */
    static List<String> registrarLote(String programa, int idLote, int paginas, int threads,
            int atrasoMs, double tempoMs, long naoConcluidas, boolean poolAlterado) {
        long esperado = tempoSequencialEsperadoMs(paginas, atrasoMs);
        double speedup = tempoMs > 0 ? esperado / tempoMs : 0;

        List<String> linhas = new ArrayList<>();
        linhas.add(String.format("== Lote %d terminado: %d páginas em %.0f ms com %d thread(s).",
                idLote, paginas, tempoMs, threads));
        linhas.add(String.format("   Uma página por vez: ~%d ms  ->  speedup estimado = %.2f",
                esperado, speedup));
        if (naoConcluidas > 0) {
            linhas.add("   Atenção: " + naoConcluidas
                    + " página(s) não foram concluídas; o tempo não é comparável.");
        }
        if (poolAlterado) {
            linhas.add("   Atenção: o número de threads mudou durante o lote;"
                    + " o tempo não é comparável.");
        }

        String linhaCsv = String.join(",",
                RegistroCsv.dataHoraAgora(),
                RegistroCsv.campo(programa),
                String.valueOf(paginas),
                String.valueOf(threads),
                String.valueOf(atrasoMs),
                RegistroCsv.numero(tempoMs),
                String.valueOf(esperado),
                RegistroCsv.numero(speedup),
                String.valueOf(naoConcluidas),
                String.valueOf(poolAlterado),
                InfoMaquina.camposCsv());
        try {
            linhas.add("   Medição salva em " + RegistroCsv.acrescentar(ARQUIVO_CSV, CABECALHO_CSV, linhaCsv));
        } catch (IOException e) {
            linhas.add("   Aviso: não foi possível salvar em " + ARQUIVO_CSV + ": " + e.getMessage());
        }
        return linhas;
    }
}
