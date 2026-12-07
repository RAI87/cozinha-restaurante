public final class Garcom implements Runnable {
    private final int numero;
    private final Balcao balcao;
    private final int tempoAnotacao;

    public Garcom(int numero, Balcao balcao, int tempoAnotacao) {
        this.numero = numero;
        this.balcao = balcao;
        this.tempoAnotacao = tempoAnotacao;
    }

    @Override
    public void run() {
        try {
            int primeiro = 10 * (numero - 1) + 1;
            for (int id = primeiro; id < primeiro + 10; id++) {
                Thread.sleep(tempoAnotacao);
                int ocupacao = balcao.colocar(new Pedido(id));
                Log.evento("Pedido " + id + " colocado pelo Garcom " + numero
                        + " (" + ocupacao + "/" + balcao.getCapacidade() + ")");
            }
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
        }
    }
}
