package revisado;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Processa pedidos: soma os itens, aplica desconto VIP e acrescimo da forma de pagamento.
 *
 * <p>Convenção de erros:
 * <ul>
 *   <li>Uso incorreto da API (argumento nulo, parcelas &lt; 1, preço nulo) lança
 *       {@link IllegalArgumentException}; nenhum estado é alterado.</li>
 *   <li>Pedido recusado por regra de negócio (sem itens ou com preço negativo) retorna
 *       {@code false}; nenhum estado é alterado.</li>
 *   <li>Pedido aceito retorna {@code true} e atualiza {@link #getUltimoTotal()}.</li>
 * </ul>
 *
 * <p>Formas de pagamento (sem diferenciar maiúsculas/minúsculas): PIX (sem acrescimo),
 * CREDITO (3% à vista ou 8% se parcelas &gt; 1). Qualquer outra forma não tem acrescimo
 * (regra herdada do legado). Valores monetários usam {@link BigDecimal}, com 2 casas
 * decimais e arredondamento HALF_UP.
 */
public class ProcessadorPedidos {

    /** Desconto VIP só vale para subtotal estritamente maior que este limite. */
    static final BigDecimal LIMITE_DESCONTO_VIP = new BigDecimal("100");
    static final BigDecimal FATOR_DESCONTO_VIP = new BigDecimal("0.90");
    static final BigDecimal TAXA_CREDITO_PARCELADO = new BigDecimal("0.08");
    static final BigDecimal TAXA_CREDITO_A_VISTA = new BigDecimal("0.03");
    private static final int CASAS = 2;

    private BigDecimal ultimoTotal = BigDecimal.ZERO.setScale(CASAS);

    /**
     * Calcula o acrescimo da forma de pagamento sobre o subtotal.
     *
     * @throws IllegalArgumentException se pagamento ou subtotal forem nulos, subtotal for
     *                                  negativo ou parcelas &lt; 1
     */
    public BigDecimal calcularAcrescimo(String pagamento, BigDecimal subtotal, int parcelas) {
        exigir(pagamento != null, "pagamento não pode ser nulo");
        exigir(subtotal != null, "subtotal não pode ser nulo");
        exigir(subtotal.signum() >= 0, "subtotal não pode ser negativo");
        exigir(parcelas >= 1, "parcelas deve ser >= 1");

        switch (pagamento.trim().toUpperCase(Locale.ROOT)) {
            case "PIX":
                return BigDecimal.ZERO.setScale(CASAS);
            case "CREDITO":
                BigDecimal taxa = parcelas > 1 ? TAXA_CREDITO_PARCELADO : TAXA_CREDITO_A_VISTA;
                return subtotal.multiply(taxa).setScale(CASAS, RoundingMode.HALF_UP);
            default:
                return BigDecimal.ZERO.setScale(CASAS);
        }
    }

    /**
     * Processa um pedido.
     *
     * @return {@code true} se o pedido foi aceito; {@code false} se foi recusado
     *         (sem itens ou com algum preço negativo)
     * @throws IllegalArgumentException se precos ou pagamento forem nulos, houver preço nulo
     *                                  ou parcelas &lt; 1
     */
    public boolean processar(BigDecimal[] precos, String pagamento, boolean vip, int parcelas) {
        exigir(precos != null, "precos não pode ser nulo");
        exigir(pagamento != null, "pagamento não pode ser nulo");
        exigir(parcelas >= 1, "parcelas deve ser >= 1");

        if (precos.length == 0) {
            return false;
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (BigDecimal preco : precos) {
            exigir(preco != null, "preço não pode ser nulo");
            if (preco.signum() < 0) {
                return false;
            }
            subtotal = subtotal.add(preco);
        }

        if (vip && subtotal.compareTo(LIMITE_DESCONTO_VIP) > 0) {
            subtotal = subtotal.multiply(FATOR_DESCONTO_VIP);
        }

        BigDecimal total = subtotal
                .add(calcularAcrescimo(pagamento, subtotal, parcelas))
                .setScale(CASAS, RoundingMode.HALF_UP);

        ultimoTotal = total;
        return true;
    }

    /** Total do último pedido aceito (0.00 se nenhum foi aceito). */
    public BigDecimal getUltimoTotal() {
        return ultimoTotal;
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}
