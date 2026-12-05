package questao3;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class NavegadorThreads {
    private static final int MAX_THREADS = 64;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int processadores = Runtime.getRuntime().availableProcessors();
        NavegadorSimulado.imprimir("Navegador web simulado com threads");
        NavegadorSimulado.imprimir("Processadores disponiveis: " + processadores);

        int quantidadeThreads = NavegadorSimulado.lerInteiro(
                scanner, "Quantidade de threads (1 a " + MAX_THREADS + "): ", 1, MAX_THREADS);
        if (quantidadeThreads < 0) {
            scanner.close();
            return;
        }

        int atraso = NavegadorSimulado.lerInteiro(
                scanner, "Atraso por etapa de carregamento em ms (0 a 10000): ", 0, 10000);
        if (atraso < 0) {
            scanner.close();
            return;
        }

        AtomicInteger proximoIdThread = new AtomicInteger(1);
        ExecutorService executor = Executors.newFixedThreadPool(quantidadeThreads, tarefa ->
                new Thread(tarefa, "Navegador-" + proximoIdThread.getAndIncrement()));
        List<NavegadorSimulado.Aba> abas = new ArrayList<NavegadorSimulado.Aba>();
        int proximoIdAba = 1;

        try {
            boolean executando = true;
            while (executando && scanner.hasNextLine()) {
                NavegadorSimulado.mostrarMenu();
                int opcao = NavegadorSimulado.lerInteiro(scanner, "Opcao: ", 0, 5);

                switch (opcao) {
                    case -1:
                        executando = false;
                        break;
                    case 1: {
                        String url = NavegadorSimulado.lerUrl(scanner, "URL: ");
                        if (url == null) {
                            executando = false;
                            break;
                        }
                        NavegadorSimulado.Aba aba = new NavegadorSimulado.Aba(proximoIdAba++, url);
                        abas.add(aba);
                        agendarCarregamento(executor, aba, atraso);
                        break;
                    }
                    case 2: {
                        int quantidade = NavegadorSimulado.lerInteiro(
                                scanner, "Quantidade de paginas no lote (1 a 20): ", 1, 20);
                        if (quantidade < 0) {
                            executando = false;
                            break;
                        }
                        List<String> urls = NavegadorSimulado.lerUrls(scanner, quantidade);
                        if (urls == null) {
                            executando = false;
                            break;
                        }
                        for (String url : urls) {
                            NavegadorSimulado.Aba aba =
                                    new NavegadorSimulado.Aba(proximoIdAba++, url);
                            abas.add(aba);
                            agendarCarregamento(executor, aba, atraso);
                        }
                        NavegadorSimulado.imprimir(
                                "Lote enviado; as paginas serao carregadas concorrentemente.");
                        break;
                    }
                    case 3:
                        NavegadorSimulado.listarAbas(abas);
                        break;
                    case 4:
                        NavegadorSimulado.fecharAba(scanner, abas);
                        break;
                    case 5:
                        NavegadorSimulado.imprimir(
                                "Threads configuradas: " + quantidadeThreads);
                        break;
                    case 0:
                        executando = false;
                        break;
                    default:
                        break;
                }
            }
        } finally {
            executor.shutdown();
            NavegadorSimulado.imprimir(
                    "Aguardando a conclusao das paginas em carregamento...");
            try {
                if (!executor.awaitTermination(1, TimeUnit.DAYS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
                NavegadorSimulado.imprimir("Espera interrompida; carregamentos cancelados.");
            }
            NavegadorSimulado.imprimir("Navegador encerrado.");
            scanner.close();
        }
    }

    private static void agendarCarregamento(
            ExecutorService executor, final NavegadorSimulado.Aba aba, final int atraso) {
        NavegadorSimulado.imprimir(
                "[Aba " + aba.id + "] Adicionada a fila: " + aba.url);
        executor.execute(() -> {
            try {
                NavegadorSimulado.carregarPagina(aba, atraso);
            } catch (InterruptedException e) {
                aba.estado = "INTERROMPIDA";
                Thread.currentThread().interrupt();
                NavegadorSimulado.imprimir("[Aba " + aba.id + "] Carregamento interrompido.");
            }
        });
    }
}
