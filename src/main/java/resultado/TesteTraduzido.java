package resultado;

import java.util.*;

public class TesteTraduzido {
       static Scanner scanner = new Scanner(System.in);

        public static void main(String[] args) {
        String nomeChef = "Isadora";
        int porcoes = 3;
        double temperatura = 25.5;
        int tempo = 10;
        System.out.println("Bem-vinda, " + nomeChef);
        if(porcoes > 0) {
        System.out.println("Ainda há porções para cozinhar!");
        } else if(temperatura > 30) {
        System.out.println("Tá quente demais!");
        } else {
        System.out.println("Sem porções, nada de comida!");
        }
        while(porcoes < 5) {
        porcoes = porcoes + 1;
        }
        for(int i = 0; i < porcoes; i = i + 1) {
        System.out.println("Mexendo a porção: ");
        System.out.println(i);
        }
        String resultado = saborEspecial("A");
        remedioPraTosse(3, 1);
        System.out.println(resultado);
        }
        public static String saborEspecial(String ingrediente){
        System.out.println("Criando receita com ingrediente especial: ");
        System.out.println(ingrediente);
        return ingrediente;
        }
        public static void remedioPraTosse(int mel, int limao){
        int resultado = mel + limao;
        System.out.println(resultado);
        }
}
