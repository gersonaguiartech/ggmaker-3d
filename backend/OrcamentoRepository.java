import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class OrcamentoRepository {
    private final List<Orcamento3D> orcamentos = new ArrayList<>();
    private final Path storagePath = Paths.get("data", "orcamentos.tsv");
    private int nextId = 1;

    public OrcamentoRepository() {
        carregarDoDisco();
        if (orcamentos.isEmpty()) {
            adicionar(new Orcamento3D(
                nextId++, "Cliente Piloto", "Enclosure + Pinos (100% Infill)",
                "PLA Técnico", 190.0, 12, 0, 1, 29.47, 190.00, "2026-12-09"
            ));
        }
    }

    public synchronized List<Orcamento3D> listarTodos() {
        List<Orcamento3D> copia = new ArrayList<>(orcamentos);
        Collections.reverse(copia);
        return copia;
    }

    public synchronized Orcamento3D criar(String cliente, String peca, String material,
                                          double pesoGramas, int horas, int minutos, int quantidade,
                                          double custoTotal, double precoFinal, String dataCriacao) {
        Orcamento3D novo = new Orcamento3D(
            nextId++, cliente, peca, material, pesoGramas,
            horas, minutos, quantidade, custoTotal, precoFinal, dataCriacao
        );
        orcamentos.add(novo);
        salvarNoDisco();
        return novo;
    }

    public synchronized boolean remover(int id) {
        boolean removed = orcamentos.removeIf(o -> o.getId() == id);
        if (removed) salvarNoDisco();
        return removed;
    }

    private void adicionar(Orcamento3D o) {
        orcamentos.add(o);
    }

    private void carregarDoDisco() {
        try {
            if (!Files.exists(storagePath)) return;
            List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\t");
                if (p.length >= 11) {
                    int id = Integer.parseInt(p[0]);
                    if (id >= nextId) nextId = id + 1;
                    orcamentos.add(new Orcamento3D(
                        id, p[1], p[2], p[3],
                        Double.parseDouble(p[4]), Integer.parseInt(p[5]),
                        Integer.parseInt(p[6]), Integer.parseInt(p[7]),
                        Double.parseDouble(p[8]), Double.parseDouble(p[9]), p[10]
                    ));
                }
            }
        } catch (Exception e) {
            System.err.println("Aviso ao carregar histórico: " + e.getMessage());
        }
    }

    private void salvarNoDisco() {
        try {
            Files.createDirectories(storagePath.getParent());
            List<String> lines = new ArrayList<>();
            for (Orcamento3D o : orcamentos) {
                lines.add(String.join("\t",
                    String.valueOf(o.getId()),
                    o.getCliente().replace("\t", " "),
                    o.getPeca().replace("\t", " "),
                    o.getMaterial().replace("\t", " "),
                    String.valueOf(o.getPesoGramas()),
                    String.valueOf(o.getHoras()),
                    String.valueOf(o.getMinutos()),
                    String.valueOf(o.getQuantidade()),
                    String.valueOf(o.getCustoTotal()),
                    String.valueOf(o.getPrecoFinal()),
                    o.getDataCriacao()
                ));
            }
            Files.write(storagePath, lines, StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("Erro ao guardar histórico: " + e.getMessage());
        }
    }
}
