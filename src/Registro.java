import java.util.concurrent.Semaphore;

public final class Registro {
    public record Resumo(int preparados, int unicos, int duplicados, int ausentes) {
    }

    private final int totalDePedidos;
    private final Semaphore mutex = new Semaphore(1);
    private final int[] contagens;
    private int preparados;

    public Registro(int totalDePedidos) {
        this.totalDePedidos = totalDePedidos;
        this.contagens = new int[totalDePedidos + 1];
    }

    public boolean marcarPronto(int id) throws InterruptedException {
        mutex.acquire();
        try {
            contagens[id]++;
            preparados++;
            return preparados == totalDePedidos;
        } finally {
            mutex.release();
        }
    }

    public Resumo conferir() throws InterruptedException {
        mutex.acquire();
        try {
            int unicos = 0;
            int duplicados = 0;
            int ausentes = 0;
            for (int id = 1; id <= totalDePedidos; id++) {
                if (contagens[id] == 0) {
                    ausentes++;
                } else {
                    unicos++;
                    duplicados += contagens[id] - 1;
                }
            }
            return new Resumo(preparados, unicos, duplicados, ausentes);
        } finally {
            mutex.release();
        }
    }
}
