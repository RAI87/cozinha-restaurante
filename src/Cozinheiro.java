import java.util.concurrent.Semaphore;

public final class Cozinheiro implements Runnable {
    private final int numero;
    private final Balcao balcao;
    private final Semaphore fornos;
    private final Registro registro;
    private final int tempoForno;

    public Cozinheiro(int numero, Balcao balcao, Semaphore fornos, Registro registro, int tempoForno) {
        this.numero = numero;
        this.balcao = balcao;
        this.fornos = fornos;
        this.registro = registro;
        this.tempoForno = tempoForno;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Balcao.Item item = balcao.retirar();
                if (item == null) {
                    break;
                }
                Pedido pedido = item.getPedido();
                if (pedido == null) {
                    Log.evento("Leitura invalida no balcao pelo Cozinheiro " + numero);
                    continue;
                }
                Log.evento("Pedido " + pedido.getId() + " retirado pelo Cozinheiro " + numero
                        + " (" + item.getOcupacao() + "/" + balcao.getCapacidade() + ")");
                fornos.acquire();
                Log.evento("Inicio do forno: Pedido " + pedido.getId()
                        + " (Cozinheiro " + numero + ")");
                Thread.sleep(tempoForno);
                Log.evento("Fim do forno: Pedido " + pedido.getId()
                        + " (Cozinheiro " + numero + ")");
                fornos.release();
                if (registro.marcarPronto(pedido.getId())) {
                    balcao.encerrar();
                }
            }
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
        }
    }
}
