public final class Log {
    private static long inicio;

    private Log() {
    }

    public static long iniciar() {
        inicio = System.currentTimeMillis();
        return inicio;
    }

    public static synchronized void evento(String mensagem) {
        long decorrido = System.currentTimeMillis() - inicio;
        System.out.println(String.format("[%5d ms] %s", decorrido, mensagem));
        System.out.flush();
    }
}
