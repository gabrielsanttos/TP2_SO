package util;

import java.util.ArrayList;
import java.util.Random;

public class ProdutoEscalar {

    public static ArrayList<Integer> criaVetor(double tamVetor) {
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
    
    public static long produtoEscalar(ArrayList<Integer> vet1, ArrayList<Integer> vet2) {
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


    public static String mostraVetor(ArrayList<Integer> vet) {
        String res = "[";

        for (int i = 0; i < vet.size(); i++){
            if(i == vet.size() -1) {res += vet.get(i);}
            else{res += vet.get(i) + ", ";}
        }
        
        res += "]";
        return res;
    }
}
