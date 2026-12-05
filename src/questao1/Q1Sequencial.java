package questao1;

import java.util.Scanner;
import util.Medidor;
import util.ProdutoEscalar;

public class Q1Sequencial {
    public static void main(String[] args) {
        Scanner scan = new Scanner(System.in);

        int tamVetores = ProdutoEscalar.lerInteiroPositivo(scan,
                "Digite a quantidade de elementos dos vetores: ");

        int[] vetor1 = ProdutoEscalar.criaVetor(tamVetores, ProdutoEscalar.SEMENTE_VETOR1);
        int[] vetor2 = ProdutoEscalar.criaVetor(tamVetores, ProdutoEscalar.SEMENTE_VETOR2);
        System.out.println("Vetores criados com " + tamVetores + " elementos cada");

        Medidor.Resultado r = Medidor.medir(() -> ProdutoEscalar.produtoEscalar(vetor1, vetor2));

        System.out.println("Resultado do produto escalar = " + r.valor());
        Medidor.imprimir(r);
        Medidor.salvarCsv("resultados/q1.csv", "Q1Sequencial", tamVetores, 1, r);
    }
}
