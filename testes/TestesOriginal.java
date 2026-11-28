import original.ProcessadorPedidos;

/**
 * Testes contra o código LEGADO. Cada teste afirma o comportamento CORRETO esperado;
 * as falhas observadas comprovam os defeitos da análise estática.
 */
public class TestesOriginal {
    private static final double D = 1e-9;

    public static void main(String[] args) {
        Verificacao.titulo("TESTES NO ORIGINAL (falhas esperadas = defeitos do legado)");

        Verificacao.caso("CT01", "acréscimo PIX", () ->
            Verificacao.igualDouble(0.0, new ProcessadorPedidos().calcularAcrescimo("PIX", 100, 1), D));
        Verificacao.caso("CT02", "acréscimo CREDITO parcelado (8%)", () ->
            Verificacao.igualDouble(8.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100, 3), D));
        Verificacao.caso("CT03", "acréscimo CREDITO à vista (3%)", () ->
            Verificacao.igualDouble(3.0, new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100, 1), D));
        Verificacao.caso("CT04", "acréscimo forma desconhecida (default)", () ->
            Verificacao.igualDouble(0.0, new ProcessadorPedidos().calcularAcrescimo("BOLETO", 100, 1), D));
        Verificacao.caso("CT05", "acréscimo 'credito' minúsculo deve ser 8%", () ->
            Verificacao.igualDouble(8.0, new ProcessadorPedidos().calcularAcrescimo("credito", 100, 3), D));
        Verificacao.caso("CT06", "pagamento nulo deve lançar IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo(null, 100, 1)));

        Verificacao.caso("CT07", "pedido simples PIX {50,30}", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(new double[]{50, 30}, "PIX", false, 1));
            Verificacao.igualDouble(80.0, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT08", "pedido sem itens deve ser recusado (false)", () ->
            Verificacao.igual(false, new ProcessadorPedidos().processar(new double[]{}, "PIX", false, 1)));
        Verificacao.caso("CT09", "pedido com preço negativo deve ser recusado (false)", () ->
            Verificacao.igual(false, new ProcessadorPedidos().processar(new double[]{-10, 20}, "PIX", false, 1)));
        Verificacao.caso("CT10", "VIP com subtotal 100 (limite, sem desconto)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(new double[]{100}, "PIX", true, 1));
            Verificacao.igualDouble(100.0, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT11", "VIP com subtotal 150 (desconto 10%)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(new double[]{150}, "PIX", true, 1));
            Verificacao.igualDouble(135.0, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT12", "VIP com subtotal 100.01 (sem arredondamento no legado)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(new double[]{100.01}, "PIX", true, 1));
            Verificacao.igualDouble(90.009, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT13", "CREDITO 3x sobre 100 = 108", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(new double[]{100}, "CREDITO", false, 3));
            Verificacao.igualDouble(108.0, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT14", "precos nulo deve lançar IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(null, "PIX", false, 1)));
        Verificacao.caso("CT15", "após pedido válido, precos nulo deve lançar exceção (estado stale)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50, 30}, "PIX", false, 1);
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> p.processar(null, "PIX", false, 1));
        });
        Verificacao.caso("CT16", "pagamento nulo no processar deve lançar exceção", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new double[]{10}, null, false, 1)));
        Verificacao.caso("CT17", "após pedido válido, pedido recusado não altera ultimoTotal", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50, 30}, "PIX", false, 1);
            Verificacao.igual(false, p.processar(new double[]{-1}, "PIX", false, 1));
            Verificacao.igualDouble(80.0, p.getUltimoTotal(), D);
        });
        Verificacao.caso("CT18", "parcelas = 0 deve lançar IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", 100, 0)));

        System.exit(Verificacao.resumo());
    }
}
