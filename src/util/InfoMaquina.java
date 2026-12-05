package util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Informações da máquina onde o programa está rodando, para registrar junto dos tempos. */
public class InfoMaquina {

    public static int nucleosLogicos() {
        return Runtime.getRuntime().availableProcessors();
    }

    /** Memória máxima que a JVM pode usar (heap), em MB. */
    public static long memoriaMaxJvmMb() {
        return Runtime.getRuntime().maxMemory() / (1024 * 1024);
    }

    public static String sistemaOperacional() {
        return System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + ")";
    }

    public static String versaoJava() {
        return System.getProperty("java.vendor") + " " + System.getProperty("java.version");
    }

    /**
     * Modelo da CPU. O Java não fornece essa informação diretamente, então ela
     * é obtida de forma diferente em cada sistema operacional.
     */
    public static String modeloCpu() {
        String so = System.getProperty("os.name").toLowerCase();
        try {
            if (so.contains("linux")) {
                for (String linha : Files.readAllLines(Path.of("/proc/cpuinfo"))) {
                    if (linha.startsWith("model name")) {
                        return linha.substring(linha.indexOf(':') + 1).trim();
                    }
                }
            } else if (so.contains("windows")) {
                String id = System.getenv("PROCESSOR_IDENTIFIER");
                if (id != null) return id.trim();
            } else if (so.contains("mac")) {
                Process p = new ProcessBuilder("sysctl", "-n", "machdep.cpu.brand_string").start();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String linha = r.readLine();
                    if (linha != null && !linha.isBlank()) return linha.trim();
                }
            }
        } catch (IOException e) {
            // cai no "desconhecido" abaixo
        }
        return "desconhecido";
    }
}
