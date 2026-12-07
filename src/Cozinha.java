import java.util.concurrent.Semaphore;

public final class Cozinha {
    private static final int TOTAL_DE_PEDIDOS = 30;
    private static final int GARCONS = 3;
    private static final int COZINHEIROS = 2;

    private Cozinha() {
    }

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Uso: java Cozinha <matricula> <fornos: 1, 2 ou 3> <modo: normal ou sem-mutex>");
            System.exit(1);
        }

        String matricula = args[0];
        int fornos;
        String modo = args[2];
        try {
            fornos = Integer.parseInt(args[1]);
        } catch (NumberFormatException excecao) {
            System.err.println("Numero de fornos invalido: " + args[1]);
            System.exit(1);
            return;
        }

        if (!matricula.matches("\\d{2,}") || fornos < 1 || fornos > 3
                || (!modo.equals("normal") && !modo.equals("sem-mutex"))) {
            System.err.println("Parametros invalidos. Uso: java Cozinha <matricula> <fornos: 1, 2 ou 3> <modo: normal ou sem-mutex>");
            System.exit(1);
        }

        int d1 = matricula.charAt(matricula.length() - 1) - '0';
        int d2 = matricula.charAt(matricula.length() - 2) - '0';
        int capacidade = 3 + (d2 % 4);
        int tempoAnotacao = 100 + 20 * d1;
        int tempoForno = 100;
        boolean semMutex = modo.equals("sem-mutex");

        System.out.println("=== A Cozinha do Restaurante ===");
        System.out.println("Matricula: " + matricula + " (d1=" + d1 + ", d2=" + d2 + ")");
        System.out.println("Capacidade do balcao: C = 3 + (" + d2 + " mod 4) = " + capacidade);
        System.out.println("Tempo de anotacao: Ta = 100 + 20 x " + d1 + " = " + tempoAnotacao + " ms");
        System.out.println("Tempo de forno: Tf = " + tempoForno + " ms");
        System.out.println("Fornos: " + fornos + " | Modo: " + modo);
        System.out.println();

        Registro registro = new Registro(TOTAL_DE_PEDIDOS);
        Balcao balcao = new Balcao(capacidade, semMutex, COZINHEIROS);
        Semaphore fornosDisponiveis = new Semaphore(fornos);

        long inicio = Log.iniciar();

        Thread[] threads = new Thread[GARCONS + COZINHEIROS];
        for (int g = 1; g <= GARCONS; g++) {
            threads[g - 1] = new Thread(new Garcom(g, balcao, tempoAnotacao), "Garcom " + g);
        }
        for (int c = 1; c <= COZINHEIROS; c++) {
            threads[GARCONS + c - 1] =
                    new Thread(new Cozinheiro(c, balcao, fornosDisponiveis, registro, tempoForno), "Cozinheiro " + c);
        }

        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException excecao) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        long tempo = System.currentTimeMillis() - inicio;
        Registro.Resumo resumo;
        try {
            resumo = registro.conferir();
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
            return;
        }
        System.out.println("Fornos: " + fornos + " | Preparados: " + resumo.preparados()
                + " | Duplicados: " + resumo.duplicados() + " | Perdidos: " + resumo.ausentes()
                + " | Tempo: " + tempo + " ms");
    }
}
