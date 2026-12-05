package questao3;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

final class NavegadorSimulado {
    interface Atualizador {
        void atualizar(String estado, String mensagem);
    }

    static final class Aba {
        final int id;
        final String url;
        volatile String estado = "NA FILA";

        Aba(int id, String url) {
            this.id = id;
            this.url = url;
        }
    }

    private NavegadorSimulado() {
    }

    static int lerInteiro(Scanner scanner, String mensagem, int minimo, int maximo) {
        while (scanner.hasNextLine()) {
            imprimir(mensagem);
            String entrada = scanner.nextLine().trim();
            try {
                int valor = Integer.parseInt(entrada);
                if (valor >= minimo && valor <= maximo) {
                    return valor;
                }
            } catch (NumberFormatException e) {
                // A entrada invalida e tratada abaixo, sem encerrar a aplicacao.
            }
            imprimir("Digite um numero entre " + minimo + " e " + maximo + ".");
        }
        return -1;
    }

    static String lerUrl(Scanner scanner, String mensagem) {
        while (scanner.hasNextLine()) {
            imprimir(mensagem);
            String entrada = scanner.nextLine().trim();
            if (!entrada.isEmpty()) {
                return normalizarUrl(entrada);
            }
            imprimir("A URL nao pode ficar vazia.");
        }
        return null;
    }

    static List<String> lerUrls(Scanner scanner, int quantidade) {
        List<String> urls = new ArrayList<String>();
        for (int i = 1; i <= quantidade; i++) {
            String url = lerUrl(scanner, "URL " + i + " de " + quantidade + ": ");
            if (url == null) {
                return null;
            }
            urls.add(url);
        }
        return urls;
    }

    static void mostrarMenu() {
        imprimir("");
        imprimir("1 - Abrir pagina");
        imprimir("2 - Abrir lote de paginas");
        imprimir("3 - Listar abas e estados");
        imprimir("4 - Fechar aba");
        imprimir("5 - Sobre o carregamento");
        imprimir("0 - Sair");
    }

    static void listarAbas(List<Aba> abas) {
        if (abas.isEmpty()) {
            imprimir("Nao ha abas abertas.");
            return;
        }
        imprimir("Abas abertas:");
        for (Aba aba : new ArrayList<Aba>(abas)) {
            imprimir("  [Aba " + aba.id + "] " + aba.estado + " - " + aba.url);
        }
    }

    static void fecharAba(Scanner scanner, List<Aba> abas) {
        if (abas.isEmpty()) {
            imprimir("Nao ha abas para fechar.");
            return;
        }
        listarAbas(abas);
        int id = lerInteiro(scanner, "Numero da aba para fechar: ", 1, Integer.MAX_VALUE);
        if (id < 0) {
            return;
        }
        for (int i = 0; i < abas.size(); i++) {
            Aba aba = abas.get(i);
            if (aba.id == id) {
                if ("CARREGANDO".equals(aba.estado) || "NA FILA".equals(aba.estado)) {
                    imprimir("Aguarde o fim do carregamento antes de fechar esta aba.");
                } else {
                    abas.remove(aba);
                    imprimir("Aba " + id + " fechada.");
                }
                return;
            }
        }
        imprimir("Aba " + id + " nao encontrada.");
    }

    static void carregarPagina(Aba aba, int atraso) throws InterruptedException {
        carregarPagina(aba, atraso, (estado, mensagem) -> { });
    }

    static void carregarPagina(Aba aba, int atraso, Atualizador atualizador)
            throws InterruptedException {
        String thread = Thread.currentThread().getName();
        atualizar(aba, "CARREGANDO", "Iniciando em " + thread + ": " + aba.url, atualizador);
        String[] etapas = {
            "Resolvendo endereco",
            "Baixando HTML e recursos",
            "Renderizando pagina"
        };
        for (String etapa : etapas) {
            atualizar(aba, "CARREGANDO - " + etapa,
                    etapa + " (thread: " + thread + ")", atualizador);
            Thread.sleep(atraso);
        }
        atualizar(aba, "CONCLUIDA", "Pagina carregada em " + thread + ": " + aba.url,
                atualizador);
    }

    private static void atualizar(
            Aba aba, String estado, String mensagem, Atualizador atualizador) {
        aba.estado = estado;
        imprimir("[Aba " + aba.id + "][" + Thread.currentThread().getName() + "] " + mensagem);
        atualizador.atualizar(estado, mensagem);
    }

    static void imprimir(String mensagem) {
        synchronized (System.out) {
            System.out.println(mensagem);
        }
    }

    static String normalizarUrl(String entrada) {
        if (entrada.startsWith("http://") || entrada.startsWith("https://")) {
            return entrada;
        }
        return "https://" + entrada;
    }
}
