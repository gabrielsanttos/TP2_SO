package questao3;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class NavegadorSequencial {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        NavegadorSimulado.imprimir("Navegador web simulado - versao sequencial");

        int atraso = NavegadorSimulado.lerInteiro(
                scanner, "Atraso por etapa de carregamento em ms (0 a 10000): ", 0, 10000);
        if (atraso < 0) {
            scanner.close();
            return;
        }

        List<NavegadorSimulado.Aba> abas = new ArrayList<NavegadorSimulado.Aba>();
        int proximoIdAba = 1;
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
                    carregarSequencialmente(aba, atraso);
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
                    NavegadorSimulado.imprimir(
                            "Lote iniciado; cada pagina sera carregada uma apos a outra.");
                    for (String url : urls) {
                        NavegadorSimulado.Aba aba =
                                new NavegadorSimulado.Aba(proximoIdAba++, url);
                        abas.add(aba);
                        carregarSequencialmente(aba, atraso);
                    }
                    NavegadorSimulado.imprimir("Lote concluido.");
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
                            "Nesta versao, as paginas sao carregadas pela thread principal.");
                    break;
                case 0:
                    executando = false;
                    break;
                default:
                    break;
            }
        }

        NavegadorSimulado.imprimir("Navegador encerrado.");
        scanner.close();
    }

    private static void carregarSequencialmente(NavegadorSimulado.Aba aba, int atraso) {
        try {
            NavegadorSimulado.carregarPagina(aba, atraso);
        } catch (InterruptedException e) {
            aba.estado = "INTERROMPIDA";
            Thread.currentThread().interrupt();
            NavegadorSimulado.imprimir("[Aba " + aba.id + "] Carregamento interrompido.");
        }
    }
}
