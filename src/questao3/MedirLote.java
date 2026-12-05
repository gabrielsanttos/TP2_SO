package questao3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import questao3.NavegadorSimulado.Aba;

/**
 * Mede um lote de páginas pelo terminal, sem abrir a janela, para que a
 * medição possa ser automatizada (scripts/medir_q3.sh). Usa o mesmo
 * carregamento simulado da janela (NavegadorSimulado.carregarPagina):
 *   - sequencial: uma página por vez, na thread principal;
 *   - threads: um pool com N threads, como no botão "Abrir lote" da janela.
 *
 * Uso: java -cp bin questao3.MedirLote <sequencial|threads> <páginas> <atraso_ms> [threads]
 */
public class MedirLote {

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || !(args[0].equals("sequencial") || args[0].equals("threads"))) {
            uso();
            return;
        }
        boolean paralelo = args[0].equals("threads");
        int paginas = positivo(args[1], "páginas");
        int atrasoMs = Integer.parseInt(args[2]);
        int threads = paralelo ? positivo(args.length > 3 ? args[3] : "", "threads") : 1;
        if (atrasoMs < 0) {
            throw new IllegalArgumentException("O atraso não pode ser negativo.");
        }

        List<Aba> abas = new ArrayList<>();
        for (int i = 1; i <= paginas; i++) {
            abas.add(new Aba(i, NavegadorSimulado.urlDoLote(1, i)));
        }
        NavegadorSimulado.Atualizador nada = (estado, mensagem) -> { };

        long inicio = System.nanoTime();
        if (paralelo) {
            AtomicInteger proximoId = new AtomicInteger(1);
            ExecutorService pool = Executors.newFixedThreadPool(threads,
                    tarefa -> new Thread(tarefa, "Navegador-" + proximoId.getAndIncrement()));
            List<Future<?>> tarefas = new ArrayList<>();
            for (Aba aba : abas) {
                tarefas.add(pool.submit(() -> {
                    NavegadorSimulado.carregarPagina(aba, atrasoMs, nada);
                    return null;
                }));
            }
            for (Future<?> tarefa : tarefas) {
                tarefa.get(); // espera todas as páginas terminarem
            }
            pool.shutdown();
        } else {
            for (Aba aba : abas) {
                NavegadorSimulado.carregarPagina(aba, atrasoMs, nada);
            }
        }
        double tempoMs = (System.nanoTime() - inicio) / 1_000_000.0;

        long naoConcluidas = abas.stream()
                .filter(a -> !NavegadorSimulado.CONCLUIDA.equals(a.estado)).count();
        String programa = paralelo ? "MedirLote-threads" : "MedirLote-sequencial";
        for (String linha : NavegadorSimulado.registrarLote(programa, 1, paginas, threads,
                atrasoMs, tempoMs, naoConcluidas, false)) {
            NavegadorSimulado.imprimir(linha);
        }
    }

    private static int positivo(String texto, String nome) {
        try {
            int valor = Integer.parseInt(texto);
            if (valor >= 1) {
                return valor;
            }
        } catch (NumberFormatException e) {
            // cai na exceção abaixo
        }
        throw new IllegalArgumentException("Quantidade de " + nome + " inválida: '" + texto + "'");
    }

    private static void uso() {
        System.out.println("Uso: java -cp bin questao3.MedirLote <sequencial|threads>"
                + " <páginas> <atraso_ms> [threads]");
        System.out.println("Ex.: java -cp bin questao3.MedirLote threads 12 100 4");
    }
}
