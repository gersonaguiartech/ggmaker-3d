import java.util.Locale;

public class Calculadora3D {

    public static class ResultadoCalculo {
        public double custoMaterial;
        public double custoEnergia;
        public double custoDepreciacao;
        public double custoPosProcessamento;
        public double custoRisco;
        public double custoUnitario;
        public double custoTotalLote;
        public double descontoLotePercent;
        public double precoUnitarioFinal;
        public double precoTotalFinal;
        public double lucroLiquido;

        public String toJson() {
            return String.format(Locale.US,
                "{\"custoMaterial\":%.2f,\"custoEnergia\":%.2f,\"custoDepreciacao\":%.2f," +
                "\"custoPosProcessamento\":%.2f,\"custoRisco\":%.2f,\"custoUnitario\":%.2f," +
                "\"custoTotalLote\":%.2f,\"descontoLotePercent\":%.1f,\"precoUnitarioFinal\":%.2f," +
                "\"precoTotalFinal\":%.2f,\"lucroLiquido\":%.2f}",
                custoMaterial, custoEnergia, custoDepreciacao, custoPosProcessamento,
                custoRisco, custoUnitario, custoTotalLote, descontoLotePercent,
                precoUnitarioFinal, precoTotalFinal, lucroLiquido
            );
        }
    }

    public static ResultadoCalculo calcular(
            double pesoGramas,
            double precoKg,
            double perdaPercent,
            int horas,
            int minutos,
            double potenciaKw,
            double tarifaKwh,
            double valorImpressora,
            double vidaUtilHoras,
            double tempoPosMinutos,
            double valorHoraTecnica,
            double riscoPercent,
            double fatorMarkup,
            int quantidade
    ) {
        ResultadoCalculo res = new ResultadoCalculo();
        if (quantidade < 1) quantidade = 1;

        double tempoTotalHoras = horas + (minutos / 60.0);

        double pesoComPerda = pesoGramas * (1.0 + (perdaPercent / 100.0));
        res.custoMaterial = (pesoComPerda / 1000.0) * precoKg;

        res.custoEnergia = potenciaKw * tempoTotalHoras * tarifaKwh;

        double taxaHoraMaquina = (vidaUtilHoras > 0) ? (valorImpressora / vidaUtilHoras) : 0.0;
        res.custoDepreciacao = taxaHoraMaquina * tempoTotalHoras;

        res.custoPosProcessamento = (tempoPosMinutos / 60.0) * valorHoraTecnica;

        double subtotalBase = res.custoMaterial + res.custoEnergia + res.custoDepreciacao + res.custoPosProcessamento;
        res.custoRisco = subtotalBase * (riscoPercent / 100.0);

        res.custoUnitario = subtotalBase + res.custoRisco;
        res.custoTotalLote = res.custoUnitario * quantidade;

        if (quantidade >= 25) {
            res.descontoLotePercent = 15.0;
        } else if (quantidade >= 10) {
            res.descontoLotePercent = 10.0;
        } else if (quantidade >= 5) {
            res.descontoLotePercent = 5.0;
        } else {
            res.descontoLotePercent = 0.0;
        }

        double precoBrutoUnitario = res.custoUnitario * fatorMarkup;
        res.precoUnitarioFinal = precoBrutoUnitario * (1.0 - (res.descontoLotePercent / 100.0));
        res.precoTotalFinal = res.precoUnitarioFinal * quantidade;
        res.lucroLiquido = res.precoTotalFinal - res.custoTotalLote;

        return res;
    }
}
