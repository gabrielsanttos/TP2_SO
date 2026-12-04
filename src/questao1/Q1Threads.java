package questao1;

import java.lang.reflect.Array;
import java.util.*;
import util.Cronometro;
import  util.ProdutoEscalar;

public class Q1Threads {
    public static void main(String args[]) {
        //Definição do Scanner
        Scanner scan = new Scanner(System.in);

        //Pedindo o número de threads como entrada
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("Sua máquina possui " + cores + " núcleos de processamento");
        System.out.println("Quantidade de threads:");
        int numThreads = scan.nextInt();

        //Pedindo a quantidade de elementos nos vetores
        System.out.println("Digite a quantidade de elementos dos vetores: ");
        double tamVetores =  scan.nextDouble();

        //Povoando os vetores
        ArrayList<Integer> vetor1 = criaVetor(tamVetores);
        ArrayList<Integer> vetor2 = criaVetor(tamVetores);

        Thread[] ts = new Thread[numThreads];
    }


}