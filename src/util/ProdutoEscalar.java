package util;

import java.util.Random;

public class ProdutoEscalar {
    // Sementes fixas: as versões sequencial e paralela geram exatamente os
    // mesmos vetores, então os resultados podem ser comparados entre si.
    public static final long SEMENTE_VETOR1 = 1;
    public static final long SEMENTE_VETOR2 = 2;

    public static int[] criaVetor(int tamVetor, long semente) {
        Random random = new Random(semente);
        int[] vet = new int[tamVetor];
        for (int i = 0; i < tamVetor; i++) {
            vet[i] = random.nextInt(1_000);
        }
        return vet;
    }

    public static long produtoEscalar(int[] vet1, int[] vet2) {
        return produtoEscalarParcial(vet1, vet2, 0, vet1.length);
    }

    /** Produto escalar apenas do intervalo [from, to). */
    public static long produtoEscalarParcial(int[] vet1, int[] vet2, int from, int to) {
        long resultado = 0;
        for (int i = from; i < to; i++) {
            resultado += (long) vet1[i] * vet2[i];
        }
        return resultado;
    }

    /**
     * Divide os vetores em numThreads faixas contíguas; cada thread calcula o
     * produto da sua faixa e grava em sua própria posição de resultados[].
     * A thread principal espera todas (join) e soma os resultados parciais.
     */
    public static long produtoEscalarParalelo(int[] vet1, int[] vet2, int numThreads)
            throws InterruptedException {
        int tam = vet1.length;
        Thread[] ts = new Thread[numThreads];
        long[] resultados = new long[numThreads];
        int chunk = tam / numThreads;

        for (int k = 0; k < numThreads; k++) {
            final int id = k;
            final int from = k * chunk;
            final int to = (k == numThreads - 1) ? tam : from + chunk;
            ts[k] = new Thread(() -> resultados[id] = produtoEscalarParcial(vet1, vet2, from, to));
            ts[k].start();
        }

        long total = 0;
        for (int k = 0; k < numThreads; k++) {
            ts[k].join();
            total += resultados[k];
        }
        return total;
    }

    public static String mostraVetor(int[] vet) {
        StringBuilder res = new StringBuilder("[");
        for (int i = 0; i < vet.length; i++) {
            res.append(vet[i]);
            if (i < vet.length - 1) res.append(", ");
        }
        return res.append("]").toString();
    }

    /** Lê um inteiro >= 1, repetindo a pergunta até receber um valor válido. */
    public static int lerInteiroPositivo(java.util.Scanner scan, String mensagem) {
        while (true) {
            System.out.println(mensagem);
            if (scan.hasNextInt()) {
                int valor = scan.nextInt();
                if (valor >= 1) return valor;
            } else if (scan.hasNext()) {
                scan.next(); // descarta entrada que não é número
            } else {
                throw new IllegalStateException("Entrada encerrada sem um valor válido.");
            }
            System.out.println("Valor inválido: digite um inteiro maior ou igual a 1.");
        }
    }
}
