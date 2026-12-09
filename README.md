# GGMaker 3D — Sistema Full-Stack de Precificação & Orçamentos 3D

![Preview da Interface GGMaker 3D](docs/preview.png)

Sistema Full-Stack desenvolvido por **Gerson Aguiar (GG)** para cálculo de custos, margem de lucro e geração de propostas comerciais de impressão 3D, calibrado para parâmetros do **Orca Slicer** e **Bambu Lab A1 Combo**.

## Arquitetura do Projeto
- **Backend (`backend/`)**: Servidor HTTP e API REST construídos em **Java puro** (`com.sun.net.httpserver.HttpServer`), sem dependências externas, com persistência em arquivo (`data/orcamentos.tsv`).
  - `ApiServer.java`: Roteador REST (`/api/calcular` e `/api/orcamentos`) e servidor de arquivos estáticos.
  - `Calculadora3D.java`: Motor de precificação (filamento com perda/purga, energia kWh, depreciação da máquina, pós-processamento, risco de falha e desconto progressivo para lotes).
  - `Orcamento3D.java` & `OrcamentoRepository.java`: Modelagem orientada a objetos e persistência.
- **Frontend (`frontend/`)**: Dashboard moderno em **Bento Grid (Dark Mode)** com gráfico dinâmico (`Chart.js`), presets de materiais (PLA, PETG, TPU, AMS Multicor), exportação PDF e gerador de proposta comercial para WhatsApp.
- **Documentação (`docs/`)**: Captura de ecrã da interface principal (`preview.png`).

## Como Executar

1. **Compile o Backend Java:**
   ```bash
   javac backend/*.java
   ```

2. **Inicie o Servidor Full-Stack:**
   ```bash
   java -cp backend ApiServer
   ```

3. **Acesse no Navegador:**
   Abra `http://localhost:8080`
