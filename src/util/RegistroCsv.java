package util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Funções auxiliares para gravar resultados em arquivos CSV. */
public final class RegistroCsv {
    private RegistroCsv() {
    }

    /**
     * Acrescenta uma linha ao arquivo, criando a pasta e o cabeçalho na primeira vez.
     * É synchronized porque threads diferentes podem gravar no mesmo arquivo.
     */
    public static synchronized Path acrescentar(String arquivo, String cabecalho, String linha)
            throws IOException {
        Path caminho = Path.of(arquivo);
        if (caminho.getParent() != null) Files.createDirectories(caminho.getParent());
        if (!Files.exists(caminho)) {
            Files.writeString(caminho, cabecalho + System.lineSeparator());
        }
        Files.writeString(caminho, linha + System.lineSeparator(), StandardOpenOption.APPEND);
        return caminho.toAbsolutePath();
    }

    /** Coloca o texto entre aspas se ele tiver vírgula ou aspas (padrão CSV). */
    public static String campo(String texto) {
        if (texto.contains(",") || texto.contains("\"")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }

    /** Número com 3 casas e ponto decimal, independente do idioma do sistema. */
    public static String numero(double valor) {
        return String.format(Locale.ROOT, "%.3f", valor);
    }

    public static String dataHoraAgora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
