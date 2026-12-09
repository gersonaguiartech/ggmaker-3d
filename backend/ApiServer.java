import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

public class ApiServer {
    private static final OrcamentoRepository repo = new OrcamentoRepository();

    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/calcular", ApiServer::handleCalcular);
        server.createContext("/api/orcamentos", ApiServer::handleOrcamentos);
        server.createContext("/", ApiServer::handleStaticFiles);

        server.setExecutor(null);
        server.start();
        System.out.println("====================================================");
        System.out.println(" GGMaker 3D - Servidor Full-Stack Ativo!");
        System.out.println(" Acesse no navegador: http://localhost:" + port);
        System.out.println("====================================================");
    }

    private static void handleCalcular(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Método não permitido\"}");
            return;
        }

        String body = readBody(exchange);
        Map<String, String> data = parseFlatJson(body);

        Calculadora3D.ResultadoCalculo res = Calculadora3D.calcular(
            getDouble(data, "pesoGramas", 100.0),
            getDouble(data, "precoKg", 110.0),
            getDouble(data, "perdaPercent", 5.0),
            getInt(data, "horas", 2),
            getInt(data, "minutos", 0),
            getDouble(data, "potenciaKw", 0.12),
            getDouble(data, "tarifaKwh", 0.95),
            getDouble(data, "valorImpressora", 3200.0),
            getDouble(data, "vidaUtilHoras", 3000.0),
            getDouble(data, "tempoPosMinutos", 15.0),
            getDouble(data, "valorHoraTecnica", 35.0),
            getDouble(data, "riscoPercent", 10.0),
            getDouble(data, "fatorMarkup", 3.0),
            getInt(data, "quantidade", 1)
        );

        sendJson(exchange, 200, res.toJson());
    }

    private static void handleOrcamentos(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        String method = exchange.getRequestMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if ("GET".equalsIgnoreCase(method)) {
            List<Orcamento3D> lista = repo.listarTodos();
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < lista.size(); i++) {
                sb.append(lista.get(i).toJson());
                if (i < lista.size() - 1) sb.append(",");
            }
            sb.append("]");
            sendJson(exchange, 200, sb.toString());
            return;
        }

        if ("POST".equalsIgnoreCase(method)) {
            String body = readBody(exchange);
            Map<String, String> data = parseFlatJson(body);
            Orcamento3D criado = repo.criar(
                data.getOrDefault("cliente", "Cliente"),
                data.getOrDefault("peca", "Peça 3D"),
                data.getOrDefault("material", "PLA"),
                getDouble(data, "pesoGramas", 0),
                getInt(data, "horas", 0),
                getInt(data, "minutos", 0),
                getInt(data, "quantidade", 1),
                getDouble(data, "custoTotal", 0),
                getDouble(data, "precoFinal", 0),
                LocalDate.now().toString()
            );
            sendJson(exchange, 201, criado.toJson());
            return;
        }

        if ("DELETE".equalsIgnoreCase(method)) {
            String query = exchange.getRequestURI().getQuery();
            int id = -1;
            if (query != null && query.startsWith("id=")) {
                id = Integer.parseInt(query.substring(3));
            }
            boolean ok = repo.remover(id);
            sendJson(exchange, ok ? 200 : 404, "{\"deleted\":" + ok + "}");
            return;
        }

        sendJson(exchange, 405, "{\"error\":\"Método não suportado\"}");
    }

    private static void handleStaticFiles(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path filePath = Paths.get("frontend", path.substring(1)).normalize();
        if (!filePath.startsWith(Paths.get("frontend")) || !Files.exists(filePath) || Files.isDirectory(filePath)) {
            sendJson(exchange, 404, "{\"error\":\"Arquivo não encontrado\"}");
            return;
        }

        String contentType = "text/plain; charset=utf-8";
        String fn = filePath.toString().toLowerCase();
        if (fn.endsWith(".html")) contentType = "text/html; charset=utf-8";
        else if (fn.endsWith(".css")) contentType = "text/css; charset=utf-8";
        else if (fn.endsWith(".js")) contentType = "application/javascript; charset=utf-8";
        else if (fn.endsWith(".svg")) contentType = "image/svg+xml";

        byte[] bytes = Files.readAllBytes(filePath);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseFlatJson(String json) {
        Map<String, String> map = new HashMap<>();
        Pattern p = Pattern.compile("\"([^\"]+)\"\s*:\s*(\"([^\"]*)\"|[^,}\]]+)");
        Matcher m = p.matcher(json);
        while (m.find()) {
            String key = m.group(1);
            String val = m.group(3) != null ? m.group(3) : m.group(2).trim();
            map.put(key, val);
        }
        return map;
    }

    private static double getDouble(Map<String, String> map, String key, double def) {
        try { return Double.parseDouble(map.get(key)); } catch (Exception e) { return def; }
    }

    private static int getInt(Map<String, String> map, String key, int def) {
        try { return (int) Double.parseDouble(map.get(key)); } catch (Exception e) { return def; }
    }
}
