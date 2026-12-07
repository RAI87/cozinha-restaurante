import java.util.concurrent.Semaphore;

public final class Balcao {
    public static final class Item {
        private final Pedido pedido;
        private final int ocupacao;

        public Item(Pedido pedido, int ocupacao) {
            this.pedido = pedido;
            this.ocupacao = ocupacao;
        }

        public Pedido getPedido() {
            return pedido;
        }

        public int getOcupacao() {
            return ocupacao;
        }
    }

    private final Pedido[] armazenamento;
    private final int capacidade;
    private final Semaphore vagas;
    private final Semaphore pedidos;
    private final Semaphore mutex;
    private final boolean exclusaoMutuaAtiva;
    private final boolean pausasDeCorrida;
    private final int cozinheiros;
    private volatile boolean encerrado;
    private int inicio;
    private int fim;
    private int tamanho;

    public Balcao(int capacidade, boolean exclusaoMutuaDesativada, int cozinheiros) {
        this.armazenamento = new Pedido[capacidade];
        this.capacidade = capacidade;
        this.vagas = new Semaphore(capacidade);
        this.pedidos = new Semaphore(0);
        this.mutex = new Semaphore(1);
        this.exclusaoMutuaAtiva = !exclusaoMutuaDesativada;
        this.pausasDeCorrida = exclusaoMutuaDesativada;
        this.cozinheiros = cozinheiros;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public int colocar(Pedido pedido) throws InterruptedException {
        vagas.acquire();
        if (exclusaoMutuaAtiva) {
            mutex.acquire();
        }
        int posicao = fim;
        if (pausasDeCorrida) {
            Thread.sleep(2);
        }
        armazenamento[posicao] = pedido;
        fim = (posicao + 1) % capacidade;
        tamanho++;
        int ocupacao = tamanho;
        if (exclusaoMutuaAtiva) {
            mutex.release();
        }
        pedidos.release();
        return ocupacao;
    }

    public Item retirar() throws InterruptedException {
        pedidos.acquire();
        if (encerrado) {
            return null;
        }
        if (exclusaoMutuaAtiva) {
            mutex.acquire();
        }
        int posicao = inicio;
        if (pausasDeCorrida) {
            Thread.sleep(2);
        }
        Pedido pedido = armazenamento[posicao];
        armazenamento[posicao] = null;
        inicio = (posicao + 1) % capacidade;
        tamanho--;
        int ocupacao = tamanho;
        if (exclusaoMutuaAtiva) {
            mutex.release();
        }
        vagas.release();
        return new Item(pedido, ocupacao);
    }

    public void encerrar() {
        encerrado = true;
        pedidos.release(cozinheiros);
    }
}
