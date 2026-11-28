import java.math.BigDecimal;
import revisado.ProcessadorPedidos;

/** Testes contra a versão REVISADA. Todos devem passar. */
public class TestesRevisado {
    private static BigDecimal bd(String v) { return new BigDecimal(v); }
    private static BigDecimal[] arr(String... v) {
        BigDecimal[] r = new BigDecimal[v.length];
        for (int i = 0; i < v.length; i++) r[i] = bd(v[i]);
        return r;
    }

    public static void main(String[] args) {
        Verificacao.titulo("TESTES NO REVISADO (todos devem passar)");

        Verificacao.caso("CT01", "acréscimo PIX", () ->
            Verificacao.igualBD("0", new ProcessadorPedidos().calcularAcrescimo("PIX", bd("100"), 1)));
        Verificacao.caso("CT02", "acréscimo CREDITO parcelado (8%)", () ->
            Verificacao.igualBD("8", new ProcessadorPedidos().calcularAcrescimo("CREDITO", bd("100"), 3)));
        Verificacao.caso("CT03", "acréscimo CREDITO à vista (3%)", () ->
            Verificacao.igualBD("3", new ProcessadorPedidos().calcularAcrescimo("CREDITO", bd("100"), 1)));
        Verificacao.caso("CT04", "acréscimo forma desconhecida (default)", () ->
            Verificacao.igualBD("0", new ProcessadorPedidos().calcularAcrescimo("BOLETO", bd("100"), 1)));
        Verificacao.caso("CT05", "acréscimo 'credito' minúsculo / com espaços = 8%", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igualBD("8", p.calcularAcrescimo("credito", bd("100"), 3));
            Verificacao.igualBD("8", p.calcularAcrescimo("  Credito ", bd("100"), 3));
        });
        Verificacao.caso("CT06", "pagamento nulo lança IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo(null, bd("100"), 1)));

        Verificacao.caso("CT07", "pedido simples PIX {50,30}", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(arr("50", "30"), "PIX", false, 1));
            Verificacao.igualBD("80", p.getUltimoTotal());
        });
        Verificacao.caso("CT08", "pedido sem itens é recusado e estado não muda", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(false, p.processar(arr(), "PIX", false, 1));
            Verificacao.igualBD("0", p.getUltimoTotal());
        });
        Verificacao.caso("CT09", "pedido com preço negativo é recusado e estado não muda", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(false, p.processar(arr("-10", "20"), "PIX", false, 1));
            Verificacao.igualBD("0", p.getUltimoTotal());
        });
        Verificacao.caso("CT10", "VIP com subtotal 100 (limite, sem desconto)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(arr("100"), "PIX", true, 1));
            Verificacao.igualBD("100", p.getUltimoTotal());
        });
        Verificacao.caso("CT11", "VIP com subtotal 150 (desconto 10%)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(arr("150"), "PIX", true, 1));
            Verificacao.igualBD("135", p.getUltimoTotal());
        });
        Verificacao.caso("CT12", "VIP com subtotal 100.01 (arredonda para 90.01)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(arr("100.01"), "PIX", true, 1));
            Verificacao.igualBD("90.01", p.getUltimoTotal());
        });
        Verificacao.caso("CT13", "CREDITO 3x sobre 100 = 108", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            Verificacao.igual(true, p.processar(arr("100"), "CREDITO", false, 3));
            Verificacao.igualBD("108", p.getUltimoTotal());
        });
        Verificacao.caso("CT14", "precos nulo lança IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(null, "PIX", false, 1)));
        Verificacao.caso("CT15", "após pedido válido, precos nulo lança exceção e preserva ultimoTotal", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(arr("50", "30"), "PIX", false, 1);
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> p.processar(null, "PIX", false, 1));
            Verificacao.igualBD("80", p.getUltimoTotal());
        });
        Verificacao.caso("CT16", "pagamento nulo no processar lança exceção", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(arr("10"), null, false, 1)));
        Verificacao.caso("CT17", "após pedido válido, pedido recusado não altera ultimoTotal", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(arr("50", "30"), "PIX", false, 1);
            Verificacao.igual(false, p.processar(arr("-1"), "PIX", false, 1));
            Verificacao.igualBD("80", p.getUltimoTotal());
        });
        Verificacao.caso("CT18", "parcelas = 0 lança IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().calcularAcrescimo("CREDITO", bd("100"), 0)));
        Verificacao.caso("CT19", "elemento nulo no array lança IllegalArgumentException", () ->
            Verificacao.esperaExcecao(IllegalArgumentException.class,
                () -> new ProcessadorPedidos().processar(new BigDecimal[]{bd("10"), null}, "PIX", false, 1)));

        System.exit(Verificacao.resumo());
    }
}
