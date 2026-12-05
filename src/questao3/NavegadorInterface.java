package questao3;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

final class NavegadorInterface {
    private static final String[] ETAPAS = {
        "Resolvendo endereço",
        "Baixando HTML e recursos",
        "Renderizando página"
    };

    private final boolean paralelo;
    private final JFrame janela;
    private final JTextField campoUrl = new JTextField(38);
    private final JSpinner atraso = new JSpinner(new SpinnerNumberModel(500, 0, 10000, 100));
    private final JSpinner quantidadeThreads;
    private final JButton botaoFecharAba = new JButton("Fechar aba");
    private final JTabbedPane abasVisuais = new JTabbedPane();
    private final JTextArea registro = new JTextArea();
    private final Map<Integer, NavegadorSimulado.Aba> abas = new HashMap<Integer, NavegadorSimulado.Aba>();
    private final Map<Integer, VisualizacaoAba> visualizacoes =
            new HashMap<Integer, VisualizacaoAba>();
    private final Map<Component, NavegadorSimulado.Aba> abaPorComponente =
            new HashMap<Component, NavegadorSimulado.Aba>();
    private final Queue<CarregamentoSequencial> filaSequencial =
            new ArrayDeque<CarregamentoSequencial>();
    private final AtomicInteger proximoIdThread = new AtomicInteger(1);
    private ExecutorService executor;
    private CarregamentoSequencial carregamentoAtual;
    private Timer temporizadorSequencial;
    private int proximoIdAba = 1;

    private NavegadorInterface(boolean paralelo) {
        this.paralelo = paralelo;
        this.janela = new JFrame(paralelo
                ? "Navegador simulado - com threads"
                : "Navegador simulado - sequencial");
        int threadsPadrao = Math.max(1,
                Math.min(64, Runtime.getRuntime().availableProcessors()));
        this.quantidadeThreads = new JSpinner(
                new SpinnerNumberModel(Math.min(2, threadsPadrao), 1, 64, 1));
    }

    static void iniciar(boolean paralelo) {
        SwingUtilities.invokeLater(() -> new NavegadorInterface(paralelo).mostrar());
    }

    private void mostrar() {
        janela.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        janela.setMinimumSize(new Dimension(760, 500));
        janela.setSize(950, 650);
        janela.setLocationByPlatform(true);

        JPanel conteudo = new JPanel(new BorderLayout(8, 8));
        conteudo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        conteudo.add(criarControles(), BorderLayout.NORTH);
        conteudo.add(criarAreaTrabalho(), BorderLayout.CENTER);
        janela.setContentPane(conteudo);

        abasVisuais.addChangeListener(evento -> atualizarBotaoFechar());
        botaoFecharAba.addActionListener(evento -> fecharAbaSelecionada());
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                encerrar();
            }
        });

        adicionarRegistro(paralelo
                ? "Modo concorrente: as páginas podem carregar ao mesmo tempo."
                : "Modo sequencial: as páginas são carregadas uma por vez.");
        adicionarRegistro("O conteúdo é simulado; não há acesso à internet.");
        janela.setVisible(true);
    }

    private JPanel criarControles() {
        JPanel painel = new JPanel();
        painel.setLayout(new javax.swing.BoxLayout(painel, javax.swing.BoxLayout.Y_AXIS));

        JPanel linhaUrl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        linhaUrl.add(new JLabel("Endereço:"));
        linhaUrl.add(campoUrl);
        JButton botaoAbrir = new JButton("Abrir página");
        botaoAbrir.addActionListener(evento -> abrirPagina());
        campoUrl.addActionListener(evento -> abrirPagina());
        linhaUrl.add(botaoAbrir);
        linhaUrl.add(botaoFecharAba);
        painel.add(linhaUrl);
        botaoFecharAba.setEnabled(false);

        JPanel linhaOpcoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        linhaOpcoes.add(new JLabel("Atraso por etapa (ms):"));
        atraso.setToolTipText("Duração simulada de cada etapa de carregamento.");
        linhaOpcoes.add(atraso);
        if (paralelo) {
            linhaOpcoes.add(new JLabel("Threads:"));
            quantidadeThreads.setToolTipText(
                    "Quantidade de carregamentos que podem ocorrer ao mesmo tempo.");
            linhaOpcoes.add(quantidadeThreads);
        } else {
            linhaOpcoes.add(new JLabel("Threads: 1 (sequencial)"));
        }
        painel.add(linhaOpcoes);
        return painel;
    }

    private Component criarAreaTrabalho() {
        registro.setEditable(false);
        registro.setLineWrap(true);
        registro.setWrapStyleWord(true);
        registro.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane painelRegistro = new JScrollPane(registro);
        painelRegistro.setPreferredSize(new Dimension(900, 150));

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
        divisoria.setResizeWeight(0.75);
        divisoria.setBorder(null);
        return divisoria;
    }

    private void abrirPagina() {
        String entrada = campoUrl.getText().trim();
        if (entrada.isEmpty()) {
            JOptionPane.showMessageDialog(janela,
                    "Digite o endereço da página.", "Endereço vazio",
                    JOptionPane.WARNING_MESSAGE);
            campoUrl.requestFocusInWindow();
            return;
        }

        String url = NavegadorSimulado.normalizarUrl(entrada);
        NavegadorSimulado.Aba aba = new NavegadorSimulado.Aba(proximoIdAba++, url);
        VisualizacaoAba visualizacao = new VisualizacaoAba(aba);
        abas.put(aba.id, aba);
        visualizacoes.put(aba.id, visualizacao);
        abaPorComponente.put(visualizacao, aba);
        abasVisuais.addTab(tituloDaAba(aba), visualizacao);
        abasVisuais.setSelectedComponent(visualizacao);
        campoUrl.setText("");
        atualizarBotaoFechar();

        adicionarRegistro("[Aba " + aba.id + "] Adicionada à fila: " + url);
        int atrasoConfigurado = (Integer) atraso.getValue();
        if (!paralelo) {
            filaSequencial.add(new CarregamentoSequencial(aba, atrasoConfigurado));
            carregarProximaSequencial();
            return;
        }

        try {
            executor().execute(() -> {
                try {
                    NavegadorSimulado.carregarPagina(
                            aba, atrasoConfigurado,
                            (estado, mensagem) -> atualizarAba(aba, estado, mensagem));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    atualizarAba(aba, "INTERROMPIDA", "Carregamento interrompido.");
                } catch (RuntimeException e) {
                    System.err.println("Falha ao carregar " + aba.url + ": " + e.getMessage());
                    atualizarAba(aba, "ERRO", "Falha no carregamento: " + e.getMessage());
                }
            });
        } catch (RejectedExecutionException e) {
            atualizarAba(aba, "ERRO", "Não foi possível iniciar o carregamento.");
            JOptionPane.showMessageDialog(janela, e.getMessage(),
                    "Falha ao iniciar carregamento", JOptionPane.ERROR_MESSAGE);
        }
    }

    private ExecutorService executor() {
        if (executor == null) {
            int quantidade = (Integer) quantidadeThreads.getValue();
            ThreadFactory fabrica = tarefa -> new Thread(
                    tarefa, "Navegador-" + proximoIdThread.getAndIncrement());
            executor = Executors.newFixedThreadPool(quantidade, fabrica);
            quantidadeThreads.setEnabled(false);
            adicionarRegistro("Pool iniciado com " + quantidade + " thread(s).");
        }
        return executor;
    }

    private void carregarProximaSequencial() {
        if (carregamentoAtual == null) {
            carregamentoAtual = filaSequencial.poll();
            if (carregamentoAtual == null) {
                return;
            }
            atualizarAba(carregamentoAtual.aba, "CARREGANDO",
                    "Iniciando em " + Thread.currentThread().getName()
                            + ": " + carregamentoAtual.aba.url);
        }

        if (carregamentoAtual.etapa == ETAPAS.length) {
            atualizarAba(carregamentoAtual.aba, "CONCLUIDA",
                    "Página carregada: " + carregamentoAtual.aba.url);
            carregamentoAtual = null;
            carregarProximaSequencial();
            return;
        }

        String etapa = ETAPAS[carregamentoAtual.etapa++];
        atualizarAba(carregamentoAtual.aba, "CARREGANDO - " + etapa,
                etapa + " (thread: " + Thread.currentThread().getName() + ")");
        temporizadorSequencial = new Timer(carregamentoAtual.atraso, evento -> {
            temporizadorSequencial = null;
            carregarProximaSequencial();
        });
        temporizadorSequencial.setRepeats(false);
        temporizadorSequencial.start();
    }

    private void atualizarAba(
            NavegadorSimulado.Aba aba, String estado, String mensagem) {
        aba.estado = estado;
        SwingUtilities.invokeLater(() -> {
            VisualizacaoAba visualizacao = visualizacoes.get(aba.id);
            if (visualizacao != null) {
                visualizacao.atualizar(estado, mensagem);
                int indice = abasVisuais.indexOfComponent(visualizacao);
                if (indice >= 0) {
                    abasVisuais.setTitleAt(indice, tituloDaAba(aba));
                }
            }
            adicionarRegistro("[Aba " + aba.id + "] " + mensagem);
            atualizarBotaoFechar();
        });
    }

    private void fecharAbaSelecionada() {
        Component selecionada = abasVisuais.getSelectedComponent();
        NavegadorSimulado.Aba aba = abaPorComponente.get(selecionada);
        if (aba == null) {
            return;
        }
        if ("CARREGANDO".equals(aba.estado) || "NA FILA".equals(aba.estado)
                || aba.estado.startsWith("CARREGANDO -")) {
            JOptionPane.showMessageDialog(janela,
                    "Aguarde o fim do carregamento antes de fechar esta aba.",
                    "Página carregando", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        abasVisuais.remove(selecionada);
        abaPorComponente.remove(selecionada);
        visualizacoes.remove(aba.id);
        abas.remove(aba.id);
        adicionarRegistro("[Aba " + aba.id + "] Aba fechada.");
        atualizarBotaoFechar();
    }

    private void encerrar() {
        boolean haCarregamentos = false;
        for (NavegadorSimulado.Aba aba : abas.values()) {
            if (aba.estado.startsWith("CARREGANDO") || "NA FILA".equals(aba.estado)) {
                haCarregamentos = true;
                break;
            }
        }
        if (haCarregamentos) {
            int escolha = JOptionPane.showConfirmDialog(janela,
                    "Há páginas carregando. Deseja encerrar e cancelar as tarefas?",
                    "Encerrar navegador", JOptionPane.YES_NO_OPTION);
            if (escolha != JOptionPane.YES_OPTION) {
                return;
            }
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        if (temporizadorSequencial != null) {
            temporizadorSequencial.stop();
        }
        janela.dispose();
    }

    private void atualizarBotaoFechar() {
        Component selecionada = abasVisuais.getSelectedComponent();
        NavegadorSimulado.Aba aba = abaPorComponente.get(selecionada);
        botaoFecharAba.setEnabled(aba != null
                && !"NA FILA".equals(aba.estado)
                && !aba.estado.startsWith("CARREGANDO"));
    }

    private String tituloDaAba(NavegadorSimulado.Aba aba) {
        if (aba.estado.startsWith("CARREGANDO")) {
            return "Aba " + aba.id + " (carregando)";
        }
        return "Aba " + aba.id + " (" + aba.estado.toLowerCase() + ")";
    }

    private void adicionarRegistro(String mensagem) {
        registro.append(mensagem + System.lineSeparator());
        registro.setCaretPosition(registro.getDocument().getLength());
    }

    private static final class VisualizacaoAba extends JPanel {
        private final JLabel estado = new JLabel();
        private final JTextArea detalhes = new JTextArea();

        VisualizacaoAba(NavegadorSimulado.Aba aba) {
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

    private static final class CarregamentoSequencial {
        final NavegadorSimulado.Aba aba;
        final int atraso;
        int etapa;

        CarregamentoSequencial(NavegadorSimulado.Aba aba, int atraso) {
            this.aba = aba;
            this.atraso = atraso;
        }
    }
}
