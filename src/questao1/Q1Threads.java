package questao1;

import java.util.Scanner;
import util.Medidor;
import util.ProdutoEscalar;

public class Q1Threads {
    public static void main(String[] args) {
        Scanner scan = new Scanner(System.in);

        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("Sua máquina possui " + cores + " núcleos de processamento");
        int numThreads = ProdutoEscalar.lerInteiroPositivo(scan, "Quantidade de threads:");
        int tamVetores = ProdutoEscalar.lerInteiroPositivo(scan,
                "Digite a quantidade de elementos dos vetores: ");

        // Mesmas sementes do Q1Sequencial: os vetores são idênticos nos dois programas
        int[] vetor1 = ProdutoEscalar.criaVetor(tamVetores, ProdutoEscalar.SEMENTE_VETOR1);
        int[] vetor2 = ProdutoEscalar.criaVetor(tamVetores, ProdutoEscalar.SEMENTE_VETOR2);
        System.out.println("Vetores criados com " + tamVetores + " elementos cada");

        // O tempo medido inclui criar, executar e aguardar (join) as threads
        Medidor.Resultado r = Medidor.medir(() -> {
            try {
                return ProdutoEscalar.produtoEscalarParalelo(vetor1, vetor2, numThreads);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        });

        System.out.println("Resultado do produto escalar = " + r.valor());
        System.out.println("Threads utilizadas: " + numThreads);
        Medidor.imprimir(r);
        Medidor.salvarCsv("resultados/q1.csv", "Q1Threads", tamVetores, numThreads, r);

        // Conferência: o resultado paralelo tem que ser igual ao sequencial
        long esperado = ProdutoEscalar.produtoEscalar(vetor1, vetor2);
        System.out.println(r.valor() == esperado
                ? "Conferência: resultado igual ao da versão sequencial"
                : "ERRO: resultado difere da versão sequencial (" + esperado + ")");
    }
}
