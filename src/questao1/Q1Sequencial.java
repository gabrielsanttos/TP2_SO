package questao1;

import java.util.*;
import util.ProdutoEscalar;

public class Q1Sequencial {
    public static void main(String args[]) {
        Scanner scan = new Scanner(System.in);
        System.out.println("Digite a quantidade de elementos dos vetores: ");

        double tamVetores = 0;
        tamVetores = scan.nextDouble();

        ArrayList<Integer> vetor1 = ProdutoEscalar.criaVetor(tamVetores);
        ArrayList<Integer> vetor2 = ProdutoEscalar.criaVetor(tamVetores);

        //System.out.println(mostraVetor(vetor1));
        //System.out.println(mostraVetor(vetor2));


        System.out.println("Resultado do produto escalar = " 
                            + ProdutoEscalar.produtoEscalar(vetor1, vetor2));
    }

}