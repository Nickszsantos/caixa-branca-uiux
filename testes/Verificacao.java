import java.math.BigDecimal;

/** Mini-framework de testes sem dependências externas (roda só com JDK). */
final class Verificacao {
    interface Teste { void executar() throws Exception; }
    interface Chamada { Object executar() throws Exception; }

    private static int total = 0;
    private static int falhas = 0;

    static void titulo(String t) {
        System.out.println("=== " + t + " ===");
    }

    static void caso(String id, String descricao, Teste teste) {
        total++;
        try {
            teste.executar();
            System.out.println("[PASSOU ] " + id + " - " + descricao);
        } catch (AssertionError e) {
            falhas++;
            System.out.println("[FALHOU ] " + id + " - " + descricao + "\n          " + e.getMessage());
        } catch (Throwable t) {
            falhas++;
            System.out.println("[FALHOU ] " + id + " - " + descricao
                    + "\n          exceção inesperada: " + t);
        }
    }

    static void igual(Object esperado, Object obtido) {
        if (!esperado.equals(obtido)) {
            throw new AssertionError("esperado=" + esperado + " observado=" + obtido);
        }
    }

    static void igualDouble(double esperado, double obtido, double delta) {
        if (Math.abs(esperado - obtido) > delta) {
            throw new AssertionError("esperado=" + esperado + " observado=" + obtido);
        }
    }

    static void igualBD(String esperado, BigDecimal obtido) {
        if (new BigDecimal(esperado).compareTo(obtido) != 0) {
            throw new AssertionError("esperado=" + esperado + " observado=" + obtido);
        }
    }

    static void esperaExcecao(Class<? extends Throwable> tipo, Chamada chamada) {
        Object retorno;
        try {
            retorno = chamada.executar();
        } catch (Throwable t) {
            if (tipo.isInstance(t)) {
                return;
            }
            throw new AssertionError("esperado exceção " + tipo.getSimpleName()
                    + ", observado exceção " + t.getClass().getSimpleName());
        }
        throw new AssertionError("esperado exceção " + tipo.getSimpleName()
                + ", observado retorno normal: " + retorno);
    }

    /** Imprime o resumo e devolve o código de saída (0 = tudo passou). */
    static int resumo() {
        System.out.println("-----");
        System.out.println("Total: " + total + " | Passaram: " + (total - falhas) + " | Falharam: " + falhas);
        return falhas == 0 ? 0 : 1;
    }
}
