package questao1;

import java.lang.reflect.Array;
import java.util.*;
import util.Cronometro;

public class Q1Sequencial {
    public static void main(String args[]) {
        Scanner scan = new Scanner(System.in);
        System.out.println("Digite a quantidade de elementos dos vetores: ");

        double tamVetores = 0;
        tamVetores = scan.nextDouble();

        ArrayList<Integer> vetor1 = criaVetor(tamVetores);
        ArrayList<Integer> vetor2 = criaVetor(tamVetores);

        //System.out.println(mostraVetor(vetor1));
        //System.out.println(mostraVetor(vetor2));


        System.out.println("Resultado do produto escalar = " 
                            + produtoEscalar(vetor1, vetor2));
    }



    static ArrayList<Integer> criaVetor(double tamVetor) {
        Random random = new Random();
        ArrayList<Integer> vet = new ArrayList<>();
        try{
            for(int i = 0; i < tamVetor; i++) {
                vet.add(random.nextInt(1_000));
            }
            System.out.println("Elementos adicionados ao vetor:" + vet.size());
        }
        catch (OutOfMemoryError e ) {
            System.out.println("Erro:" + e.getMessage());
        }
        return vet;
    }
    
    static long produtoEscalar(ArrayList<Integer> vet1, ArrayList<Integer> vet2) {
        long resultado = 0;
        Cronometro cronometro = new Cronometro();  
        cronometro.iniciar();
        for (int i = 0; i < vet1.size(); i++){
            resultado += vet1.get(i) * vet2.get(i);
        }
        cronometro.parar();
        System.out.println("Tempo de execução em ms: " + 
                            cronometro.getMilissegundos() + "ms");
        
        System.out.println("Tempo de execução em segundos: " +
            cronometro.getSegundos() + "s");
                            

        return resultado;
    }


    static String mostraVetor(ArrayList<Integer> vet) {
        String res = "[";

        for (int i = 0; i < vet.size(); i++){
            if(i == vet.size() -1) {res += vet.get(i);}
            else{res += vet.get(i) + ", ";}
        }
        
        res += "]";
        return res;
    }
}