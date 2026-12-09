public class Orcamento3D {
    private int id;
    private String cliente;
    private String peca;
    private String material;
    private double pesoGramas;
    private int horas;
    private int minutos;
    private int quantidade;
    private double custoTotal;
    private double precoFinal;
    private String dataCriacao;

    public Orcamento3D(int id, String cliente, String peca, String material,
                       double pesoGramas, int horas, int minutos, int quantidade,
                       double custoTotal, double precoFinal, String dataCriacao) {
        this.id = id;
        this.cliente = cliente;
        this.peca = peca;
        this.material = material;
        this.pesoGramas = pesoGramas;
        this.horas = horas;
        this.minutos = minutos;
        this.quantidade = quantidade;
        this.custoTotal = custoTotal;
        this.precoFinal = precoFinal;
        this.dataCriacao = dataCriacao;
    }

    public int getId() { return id; }
    public String getCliente() { return cliente; }
    public String getPeca() { return peca; }
    public String getMaterial() { return material; }
    public double getPesoGramas() { return pesoGramas; }
    public int getHoras() { return horas; }
    public int getMinutos() { return minutos; }
    public int getQuantidade() { return quantidade; }
    public double getCustoTotal() { return custoTotal; }
    public double getPrecoFinal() { return precoFinal; }
    public String getDataCriacao() { return dataCriacao; }

    public String toJson() {
        return String.format(java.util.Locale.US,
            "{\"id\":%d,\"cliente\":\"%s\",\"peca\":\"%s\",\"material\":\"%s\"," +
            "\"pesoGramas\":%.2f,\"horas\":%d,\"minutos\":%d,\"quantidade\":%d," +
            "\"custoTotal\":%.2f,\"precoFinal\":%.2f,\"dataCriacao\":\"%s\"}",
            id, escapeJson(cliente), escapeJson(peca), escapeJson(material),
            pesoGramas, horas, minutos, quantidade, custoTotal, precoFinal, escapeJson(dataCriacao)
        );
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }
}
