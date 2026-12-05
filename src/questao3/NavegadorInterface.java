package questao3;

import static questao3.NavegadorSimulado.CANCELADA;
import static questao3.NavegadorSimulado.CONCLUIDA;
import static questao3.NavegadorSimulado.ERRO;
import static questao3.NavegadorSimulado.NA_FILA;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RepaintManager;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import questao3.NavegadorSimulado.Aba;
import util.InfoMaquina;
import util.RegistroCsv;

/**
 * Janela do navegador simulado, usada pelas duas versões.
 *
 * Com threads: cada página é carregada por uma thread de um pool de tamanho
 * configurável; a interface continua respondendo e é possível cancelar.
 *
 * Sequencial: a página é carregada na própria thread da interface (EDT),
 * como faria um programa sem threads. Enquanto carrega, a janela não responde
 * a cliques nem a digitação; ela só é redesenhada à força (paintImmediately)
 * para que o progresso apareça na tela.
 */
final class NavegadorInterface {
    private static final String ARQUIVO_CSV = "resultados/q3.csv";
    private static final String CABECALHO_CSV =
            "data_hora,programa,paginas,threads,atraso_ms,tempo_ms,"
            + "tempo_sequencial_esperado_ms,speedup_estimado,nao_concluidas,pool_alterado,"
            + InfoMaquina.CABECALHO_CSV;
    private static final Color COR_BLOQUEADA = new Color(180, 0, 0);
    private static final Color COR_LIVRE = new Color(0, 110, 0);

    private final boolean paralelo;
    private final JFrame janela;
    private final JTextField campoUrl = new JTextField(32);
    private final JSpinner atraso = new JSpinner(new SpinnerNumberModel(500, 0, 10000, 100));
    private final JSpinner quantidadeThreads = new JSpinner(new SpinnerNumberModel(3, 1, 64, 1));
    private final JSpinner tamanhoLote = new JSpinner(new SpinnerNumberModel(6, 1, 50, 1));
    private final JButton botaoFecharAba = new JButton("Fechar aba");
    private final JButton botaoCancelar = new JButton("Cancelar carregamento");
    private final JLabel status = new JLabel(" ");
    private final JTabbedPane abasVisuais = new JTabbedPane();
    private final JTextArea registro = new JTextArea();

    // Os mapas abaixo só são acessados pela thread da interface (EDT)
    private final Map<Integer, VisualizacaoAba> visualizacoes = new HashMap<>();
    private final Map<Component, Aba> abaPorComponente = new HashMap<>();
    private final Map<Integer, Future<?>> tarefas = new HashMap<>();
    private final Map<Integer, Lote> loteDaAba = new HashMap<>();

    private final AtomicInteger proximoIdThread = new AtomicInteger(1);
    private ThreadPoolExecutor executor;
    private Timer temporizadorStatus;
    private int proximoIdAba = 1;
    private int proximoIdLote = 1;

    /** Grupo de páginas abertas juntas, para medir o tempo total. */
    private static final class Lote {
        final int id;
        final int atrasoMs;
        final int threads;
        final List<Aba> abas = new ArrayList<>();
        AtomicInteger restantes;
        long inicio;
        // true se o número de threads mudou enquanto o lote carregava
        volatile boolean poolAlterado;

        Lote(int id, int atrasoMs, int threads) {
            this.id = id;
            this.atrasoMs = atrasoMs;
            this.threads = threads;
        }
    }

    private NavegadorInterface(boolean paralelo) {
        this.paralelo = paralelo;
        this.janela = new JFrame(paralelo
                ? "Navegador simulado - com threads"
                : "Navegador simulado - sequencial (sem threads)");
    }

    static void iniciar(boolean paralelo) {
        SwingUtilities.invokeLater(() -> new NavegadorInterface(paralelo).mostrar());
    }

    // ------------------------------------------------------------------ janela

    private void mostrar() {
        janela.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        janela.setMinimumSize(new Dimension(820, 520));
        janela.setSize(1000, 680);
        janela.setLocationByPlatform(true);

        JPanel conteudo = new JPanel(new BorderLayout(8, 8));
        conteudo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        conteudo.add(criarControles(), BorderLayout.NORTH);
        conteudo.add(criarAreaTrabalho(), BorderLayout.CENTER);
        janela.setContentPane(conteudo);

        abasVisuais.addChangeListener(evento -> atualizarBotoes());
        botaoFecharAba.addActionListener(evento -> fecharAbaSelecionada());
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                encerrar();
            }
        });

        if (paralelo) {
            adicionarRegistro("Modo com threads: cada página é carregada por uma thread do pool;"
                    + " a interface continua respondendo.");
            // Atualiza periodicamente o painel com o estado do pool de threads
            temporizadorStatus = new Timer(200, evento -> atualizarStatus());
            temporizadorStatus.start();
        } else {
            adicionarRegistro("Modo sequencial: as páginas são carregadas uma por vez pela própria"
                    + " thread da interface. Durante o carregamento a janela NÃO responde.");
        }
        adicionarRegistro("O conteúdo é simulado; não há acesso à internet.");
        atualizarStatus();
        atualizarBotoes();
        janela.setVisible(true);
    }

    private JPanel criarControles() {
        JPanel painel = new JPanel();
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));

        JPanel linhaUrl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        linhaUrl.add(new JLabel("Endereço:"));
        linhaUrl.add(campoUrl);
        JButton botaoAbrir = new JButton("Abrir página");
        botaoAbrir.addActionListener(evento -> abrirPagina());
        campoUrl.addActionListener(evento -> abrirPagina());
        linhaUrl.add(botaoAbrir);
        linhaUrl.add(botaoFecharAba);
        if (paralelo) {
            botaoCancelar.addActionListener(evento -> cancelarSelecionada());
            linhaUrl.add(botaoCancelar);
        }
        painel.add(linhaUrl);

        JPanel linhaOpcoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        linhaOpcoes.add(new JLabel("Atraso por etapa (ms):"));
        atraso.setToolTipText("Duração simulada de cada etapa de carregamento.");
        linhaOpcoes.add(atraso);
        if (paralelo) {
            linhaOpcoes.add(new JLabel("Threads:"));
            quantidadeThreads.setToolTipText("Quantidade de páginas carregadas ao mesmo tempo."
                    + " Pode ser alterada a qualquer momento.");
            quantidadeThreads.addChangeListener(evento -> redimensionarPool());
            linhaOpcoes.add(quantidadeThreads);
        } else {
            linhaOpcoes.add(new JLabel("Threads: 1 (sequencial)"));
        }
        linhaOpcoes.add(new JLabel("   Páginas no lote:"));
        linhaOpcoes.add(tamanhoLote);
        JButton botaoLote = new JButton("Abrir lote (medir tempo)");
        botaoLote.addActionListener(evento -> abrirLote());
        linhaOpcoes.add(botaoLote);
        painel.add(linhaOpcoes);

        JPanel linhaStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        linhaStatus.add(status);
        painel.add(linhaStatus);
        return painel;
    }

    private Component criarAreaTrabalho() {
        registro.setEditable(false);
        registro.setLineWrap(true);
        registro.setWrapStyleWord(true);
        registro.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane painelRegistro = new JScrollPane(registro);
        painelRegistro.setPreferredSize(new Dimension(900, 170));

        JPanel painelAtividade = new JPanel(new BorderLayout(4, 4));
        painelAtividade.setBorder(BorderFactory.createTitledBorder("Atividade e threads"));
        painelAtividade.add(painelRegistro, BorderLayout.CENTER);
        JButton limparRegistro = new JButton("Limpar");
        limparRegistro.addActionListener(evento -> registro.setText(""));
        JPanel linhaLimpar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        linhaLimpar.add(limparRegistro);
        painelAtividade.add(linhaLimpar, BorderLayout.SOUTH);

        JSplitPane divisoria = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT, abasVisuais, painelAtividade);
        divisoria.setResizeWeight(0.7);
        divisoria.setBorder(null);
        return divisoria;
    }

    // ------------------------------------------------------- abrir páginas

    private void abrirPagina() {
        String entrada = campoUrl.getText().trim();
        if (entrada.isEmpty()) {
            JOptionPane.showMessageDialog(janela, "Digite o endereço da página.",
                    "Endereço vazio", JOptionPane.WARNING_MESSAGE);
            campoUrl.requestFocusInWindow();
            return;
        }
        campoUrl.setText("");
        Aba aba = criarAba(NavegadorSimulado.normalizarUrl(entrada));
        carregar(List.of(aba), (Integer) atraso.getValue(), null);
    }

    private void abrirLote() {
        int paginas = (Integer) tamanhoLote.getValue();
        int atrasoMs = (Integer) atraso.getValue();
        int threads = paralelo ? (Integer) quantidadeThreads.getValue() : 1;
        Lote lote = new Lote(proximoIdLote++, atrasoMs, threads);
        for (int i = 1; i <= paginas; i++) {
            lote.abas.add(criarAba(NavegadorSimulado.urlDoLote(lote.id, i)));
        }
        long esperado = NavegadorSimulado.tempoSequencialEsperadoMs(paginas, atrasoMs);
        adicionarRegistro(String.format("== Lote %d: %d páginas, %d ms por etapa, %d thread(s)."
                + " Uma por vez levaria cerca de %d ms.", lote.id, paginas, atrasoMs, threads, esperado));
        carregar(lote.abas, atrasoMs, lote);
    }

    private Aba criarAba(String url) {
        Aba aba = new Aba(proximoIdAba++, url);
        VisualizacaoAba visualizacao = new VisualizacaoAba(aba);
        visualizacoes.put(aba.id, visualizacao);
        abaPorComponente.put(visualizacao, aba);
        abasVisuais.addTab(tituloDaAba(aba.id, aba.estado), visualizacao);
        abasVisuais.setSelectedComponent(visualizacao);
        adicionarRegistro("[Aba " + aba.id + "] Adicionada à fila: " + url);
        return aba;
    }

    private void carregar(List<Aba> novas, int atrasoMs, Lote lote) {
        if (lote != null) {
            lote.restantes = new AtomicInteger(novas.size());
            lote.inicio = System.nanoTime();
        }
        if (paralelo) {
            for (Aba aba : novas) {
                submeter(aba, atrasoMs, lote);
            }
        } else {
            carregarBloqueando(novas, atrasoMs, lote);
        }
        atualizarBotoes();
    }

    // ------------------------------------------------- versão com threads

    private ThreadPoolExecutor executor() {
        if (executor == null) {
            int quantidade = (Integer) quantidadeThreads.getValue();
            executor = new ThreadPoolExecutor(quantidade, quantidade, 0L, TimeUnit.MILLISECONDS,
                    new LinkedBlockingQueue<>(),
                    tarefa -> new Thread(tarefa, "Navegador-" + proximoIdThread.getAndIncrement()));
            adicionarRegistro("Pool iniciado com " + quantidade + " thread(s).");
        }
        return executor;
    }

    /** Muda o tamanho do pool em tempo de execução (threads extras são criadas ou encerradas). */
    private void redimensionarPool() {
        if (executor == null) {
            return;
        }
        int quantidade = (Integer) quantidadeThreads.getValue();
        // A ordem importa: o máximo nunca pode ficar menor que o núcleo do pool
        if (quantidade > executor.getMaximumPoolSize()) {
            executor.setMaximumPoolSize(quantidade);
            executor.setCorePoolSize(quantidade);
        } else {
            executor.setCorePoolSize(quantidade);
            executor.setMaximumPoolSize(quantidade);
        }
        adicionarRegistro("Pool ajustado para " + quantidade + " thread(s).");
        // Lotes em andamento passam a ter medições que misturam dois tamanhos de pool
        for (Lote lote : loteDaAba.values()) {
            if (lote.restantes.get() > 0) {
                lote.poolAlterado = true;
            }
        }
        atualizarStatus();
    }

    private void submeter(Aba aba, int atrasoMs, Lote lote) {
        NavegadorSimulado.Atualizador naInterface = (estado, mensagem) ->
                SwingUtilities.invokeLater(() -> aplicarAtualizacao(aba, estado, mensagem));
        try {
            Future<?> tarefa = executor().submit(() -> {
                // Este bloco roda numa thread do pool, não na thread da interface
                try {
                    NavegadorSimulado.carregarPagina(aba, atrasoMs, naInterface);
                } catch (InterruptedException e) {
                    NavegadorSimulado.atualizar(aba, CANCELADA, "Carregamento cancelado: "
                            + Thread.currentThread().getName() + " foi interrompida.", naInterface);
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    NavegadorSimulado.atualizar(aba, ERRO,
                            "Falha no carregamento: " + e.getMessage(), naInterface);
                } finally {
                    finalizar(aba, lote);
                }
            });
            tarefas.put(aba.id, tarefa);
            if (lote != null) {
                loteDaAba.put(aba.id, lote);
            }
        } catch (RejectedExecutionException e) {
            NavegadorSimulado.atualizar(aba, ERRO, "Não foi possível iniciar o carregamento.",
                    (estado, mensagem) -> aplicarAtualizacao(aba, estado, mensagem));
            finalizar(aba, lote);
        }
    }

    private void cancelarSelecionada() {
        Aba aba = abaSelecionada();
        if (aba == null || !aba.emAndamento()) {
            return;
        }
        Future<?> tarefa = tarefas.get(aba.id);
        boolean estavaNaFila = NA_FILA.equals(aba.estado);
        // cancel(true) interrompe a thread que está carregando a página
        if (tarefa != null && tarefa.cancel(true)) {
            if (estavaNaFila) {
                // A tarefa nem começou: nenhuma thread vai tratar o cancelamento
                executor.purge();
                NavegadorSimulado.atualizar(aba, CANCELADA,
                        "Carregamento cancelado antes de começar (removido da fila).",
                        (estado, mensagem) -> aplicarAtualizacao(aba, estado, mensagem));
                finalizar(aba, loteDaAba.get(aba.id));
            } else {
                adicionarRegistro("[Aba " + aba.id + "] Cancelamento solicitado: interrompendo a thread.");
            }
        }
        atualizarBotoes();
    }

    // --------------------------------------------------- versão sequencial

    /**
     * Carrega as páginas uma por vez na thread da interface. Enquanto isso,
     * nenhum evento (clique, digitação, fechar janela) é processado.
     */
    private void carregarBloqueando(List<Aba> novas, int atrasoMs, Lote lote) {
        repintarAgora();
        for (Aba aba : novas) {
            status.setForeground(COR_BLOQUEADA);
            status.setText("INTERFACE BLOQUEADA: a thread " + Thread.currentThread().getName()
                    + " está ocupada carregando a aba " + aba.id
                    + ". Cliques e digitação não respondem.");
            try {
                NavegadorSimulado.carregarPagina(aba, atrasoMs, (estado, mensagem) -> {
                    aplicarAtualizacao(aba, estado, mensagem);
                    repintarAgora();
                });
            } catch (InterruptedException e) {
                NavegadorSimulado.atualizar(aba, CANCELADA, "Carregamento interrompido.",
                        (estado, mensagem) -> aplicarAtualizacao(aba, estado, mensagem));
            } finally {
                finalizar(aba, lote);
            }
        }
        atualizarStatus();
    }

    /**
     * Como a thread da interface está ocupada, a tela não seria redesenhada.
     * Aqui o layout e o desenho são feitos na hora, só para mostrar o progresso.
     */
    private void repintarAgora() {
        JComponent raiz = janela.getRootPane();
        RepaintManager.currentManager(raiz).validateInvalidComponents();
        raiz.paintImmediately(0, 0, raiz.getWidth(), raiz.getHeight());
    }

    // ------------------------------------------------------ comum às duas

    /**
     * Marca o fim (concluído, cancelado ou erro) do carregamento de uma aba.
     * Pode ser chamado de qualquer thread; o compareAndSet garante que cada
     * aba seja contada uma única vez, mesmo se duas threads chegarem aqui.
     */
    private void finalizar(Aba aba, Lote lote) {
        if (!aba.finalizada.compareAndSet(false, true)) {
            return;
        }
        if (lote != null && lote.restantes.decrementAndGet() == 0) {
            concluirLote(lote);
        }
    }

    private void concluirLote(Lote lote) {
        double tempoMs = (System.nanoTime() - lote.inicio) / 1_000_000.0;
        int paginas = lote.abas.size();
        long esperado = NavegadorSimulado.tempoSequencialEsperadoMs(paginas, lote.atrasoMs);
        double speedup = tempoMs > 0 ? esperado / tempoMs : 0;
        long naoConcluidas = lote.abas.stream().filter(a -> !CONCLUIDA.equals(a.estado)).count();

        List<String> linhas = new ArrayList<>();
        linhas.add(String.format("== Lote %d terminado: %d páginas em %.0f ms com %d thread(s).",
                lote.id, paginas, tempoMs, lote.threads));
        linhas.add(String.format("   Uma página por vez: ~%d ms  ->  speedup estimado = %.2f",
                esperado, speedup));
        if (naoConcluidas > 0) {
            linhas.add("   Atenção: " + naoConcluidas
                    + " página(s) não foram concluídas; o tempo não é comparável.");
        }
        if (lote.poolAlterado) {
            linhas.add("   Atenção: o número de threads mudou durante o lote;"
                    + " o tempo não é comparável.");
        }

        String linhaCsv = String.join(",",
                RegistroCsv.dataHoraAgora(),
                paralelo ? "NavegadorThreads" : "NavegadorSequencial",
                String.valueOf(paginas),
                String.valueOf(lote.threads),
                String.valueOf(lote.atrasoMs),
                RegistroCsv.numero(tempoMs),
                String.valueOf(esperado),
                RegistroCsv.numero(speedup),
                String.valueOf(naoConcluidas),
                String.valueOf(lote.poolAlterado),
                InfoMaquina.camposCsv());
        try {
            linhas.add("   Medição salva em " + RegistroCsv.acrescentar(ARQUIVO_CSV, CABECALHO_CSV, linhaCsv));
        } catch (IOException e) {
            linhas.add("   Aviso: não foi possível salvar em " + ARQUIVO_CSV + ": " + e.getMessage());
        }

        for (String linha : linhas) {
            NavegadorSimulado.imprimir(linha);
        }
        SwingUtilities.invokeLater(() -> linhas.forEach(this::adicionarRegistro));
    }

    /** Aplica uma mudança de estado na tela. Só pode rodar na thread da interface. */
    private void aplicarAtualizacao(Aba aba, String estado, String mensagem) {
        VisualizacaoAba visualizacao = visualizacoes.get(aba.id);
        if (visualizacao != null) {
            visualizacao.atualizar(estado, mensagem);
            int indice = abasVisuais.indexOfComponent(visualizacao);
            if (indice >= 0) {
                abasVisuais.setTitleAt(indice, tituloDaAba(aba.id, estado));
            }
        }
        adicionarRegistro("[Aba " + aba.id + "] " + mensagem);
        atualizarBotoes();
    }

    private void atualizarStatus() {
        if (paralelo) {
            String pool = (executor == null)
                    ? "pool ainda não iniciado"
                    : String.format("pool com %d thread(s): %d ocupada(s), %d página(s) na fila",
                            executor.getCorePoolSize(), executor.getActiveCount(),
                            executor.getQueue().size());
            status.setForeground(COR_LIVRE);
            status.setText("Interface livre (a thread da interface só desenha a tela) | " + pool);
            atualizarBotoes();
        } else {
            status.setForeground(COR_LIVRE);
            status.setText("Interface livre: a thread da interface está aguardando comandos.");
        }
    }

    private void fecharAbaSelecionada() {
        Component selecionada = abasVisuais.getSelectedComponent();
        Aba aba = abaPorComponente.get(selecionada);
        if (aba == null) {
            return;
        }
        if (aba.emAndamento()) {
            JOptionPane.showMessageDialog(janela,
                    "Cancele ou aguarde o fim do carregamento antes de fechar esta aba.",
                    "Página carregando", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        abasVisuais.remove(selecionada);
        abaPorComponente.remove(selecionada);
        visualizacoes.remove(aba.id);
        tarefas.remove(aba.id);
        loteDaAba.remove(aba.id);
        adicionarRegistro("[Aba " + aba.id + "] Aba fechada.");
        atualizarBotoes();
    }

    private void encerrar() {
        boolean haCarregamentos = abaPorComponente.values().stream().anyMatch(Aba::emAndamento);
        if (haCarregamentos) {
            int escolha = JOptionPane.showConfirmDialog(janela,
                    "Há páginas carregando. Deseja encerrar e cancelar as tarefas?",
                    "Encerrar navegador", JOptionPane.YES_NO_OPTION);
            if (escolha != JOptionPane.YES_OPTION) {
                return;
            }
        }
        if (temporizadorStatus != null) {
            temporizadorStatus.stop();
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        janela.dispose();
    }

    private Aba abaSelecionada() {
        return abaPorComponente.get(abasVisuais.getSelectedComponent());
    }

    private void atualizarBotoes() {
        Aba aba = abaSelecionada();
        botaoFecharAba.setEnabled(aba != null && !aba.emAndamento());
        botaoCancelar.setEnabled(aba != null && aba.emAndamento());
    }

    private static String tituloDaAba(int id, String estado) {
        if (estado.startsWith(NavegadorSimulado.CARREGANDO)) {
            return "Aba " + id + " (carregando)";
        }
        return "Aba " + id + " (" + estado.toLowerCase() + ")";
    }

    private void adicionarRegistro(String mensagem) {
        registro.append(mensagem + System.lineSeparator());
        registro.setCaretPosition(registro.getDocument().getLength());
    }

    private static final class VisualizacaoAba extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JLabel estado = new JLabel();
        private final JTextArea detalhes = new JTextArea();

        VisualizacaoAba(Aba aba) {
            super(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
            estado.setFont(estado.getFont().deriveFont(Font.BOLD, 16f));
            add(estado, BorderLayout.NORTH);

            detalhes.setEditable(false);
            detalhes.setLineWrap(true);
            detalhes.setWrapStyleWord(true);
            detalhes.setText("Endereço: " + aba.url + System.lineSeparator()
                    + "O carregamento desta página é simulado.");
            add(new JScrollPane(detalhes), BorderLayout.CENTER);
            atualizar(aba.estado, "Página adicionada à fila.");
        }

        void atualizar(String novoEstado, String mensagem) {
            estado.setText("Estado: " + novoEstado);
            detalhes.append(System.lineSeparator() + mensagem);
            detalhes.setCaretPosition(detalhes.getDocument().getLength());
        }
    }
}
