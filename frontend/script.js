const API_BASE = window.location.origin.startsWith("http") && !window.location.port.includes("5500")
  ? ""
  : "http://localhost:8080";

let ultimoResultado = null;
let costChart = null;
let apiOnline = false;

const camposIds = [
  "pesoGramas", "precoKg", "perdaPercent", "horas", "minutos",
  "potenciaKw", "tarifaKwh", "valorImpressora", "vidaUtilHoras",
  "tempoPosMinutos", "valorHoraTecnica", "riscoPercent", "fatorMarkup", "quantidade"
];

function formatBRL(val) {
  return val.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

function lerFormulario() {
  const payload = {
    cliente: document.getElementById("cliente").value.trim() || "Cliente",
    peca: document.getElementById("peca").value.trim() || "Peça 3D",
    material: document.getElementById("material").value.trim() || "PLA"
  };
  camposIds.forEach(id => {
    payload[id] = parseFloat(document.getElementById(id).value) || 0;
  });
  return payload;
}

function calcularLocalFallback(d) {
  const qtd = Math.max(1, d.quantidade);
  const tempoH = d.horas + (d.minutos / 60);
  const custoMaterial = ((d.pesoGramas * (1 + d.perdaPercent / 100)) / 1000) * d.precoKg;
  const custoEnergia = d.potenciaKw * tempoH * d.tarifaKwh;
  const custoDepreciacao = (d.vidaUtilHoras > 0 ? d.valorImpressora / d.vidaUtilHoras : 0) * tempoH;
  const custoPosProcessamento = (d.tempoPosMinutos / 60) * d.valorHoraTecnica;
  const sub = custoMaterial + custoEnergia + custoDepreciacao + custoPosProcessamento;
  const custoRisco = sub * (d.riscoPercent / 100);
  const custoUnitario = sub + custoRisco;
  const custoTotalLote = custoUnitario * qtd;

  let descontoLotePercent = 0;
  if (qtd >= 25) descontoLotePercent = 15;
  else if (qtd >= 10) descontoLotePercent = 10;
  else if (qtd >= 5) descontoLotePercent = 5;

  const precoUnitarioFinal = (custoUnitario * d.fatorMarkup) * (1 - descontoLotePercent / 100);
  const precoTotalFinal = precoUnitarioFinal * qtd;
  const lucroLiquido = precoTotalFinal - custoTotalLote;

  return {
    custoMaterial, custoEnergia, custoDepreciacao, custoPosProcessamento,
    custoRisco, custoUnitario, custoTotalLote, descontoLotePercent,
    precoUnitarioFinal, precoTotalFinal, lucroLiquido
  };
}

async function atualizarCalculo() {
  const dados = lerFormulario();
  const statusEl = document.getElementById("api-status");

  try {
    const resp = await fetch(`${API_BASE}/api/calcular`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(dados)
    });
    if (!resp.ok) throw new Error("API offline");
    ultimoResultado = await resp.json();
    apiOnline = true;
    statusEl.className = "status-pill online";
    statusEl.innerHTML = `<span class="pulse"></span> API Java Conectada (Porta 8080)`;
  } catch (e) {
    ultimoResultado = calcularLocalFallback(dados);
    apiOnline = false;
    statusEl.className = "status-pill";
    statusEl.innerHTML = `<span class="pulse"></span> Modo Offline (Inicie ApiServer.java)`;
  }

  renderizarResultados(dados, ultimoResultado);
}

function renderizarResultados(dados, res) {
  document.getElementById("kpi-custo").textContent = formatBRL(res.custoTotalLote);
  document.getElementById("kpi-preco").textContent = formatBRL(res.precoTotalFinal);
  document.getElementById("kpi-lucro").textContent = formatBRL(res.lucroLiquido);

  const badge = document.getElementById("desconto-badge");
  badge.textContent = dados.quantidade === 1
    ? "Jogo Piloto (0% desc.)"
    : `Lote ${dados.quantidade} un. (-${res.descontoLotePercent}% desc. | ${formatBRL(res.precoUnitarioFinal)}/un)`;

  const breakdown = document.getElementById("breakdown-list");
  breakdown.innerHTML = `
    <div class="breakdown-item"><span>Filamento (${dados.pesoGramas}g + ${dados.perdaPercent}% perda)</span><strong class="mono">${formatBRL(res.custoMaterial * dados.quantidade)}</strong></div>
    <div class="breakdown-item"><span>Energia + Depreciação Bambu A1</span><strong class="mono">${formatBRL((res.custoEnergia + res.custoDepreciacao) * dados.quantidade)}</strong></div>
    <div class="breakdown-item"><span>Mão de Obra / Pós-processamento</span><strong class="mono">${formatBRL(res.custoPosProcessamento * dados.quantidade)}</strong></div>
    <div class="breakdown-item"><span>Margem Segurança Falha (${dados.riscoPercent}%)</span><strong class="mono">${formatBRL(res.custoRisco * dados.quantidade)}</strong></div>
  `;

  atualizarGrafico(res, dados.quantidade);
  gerarTextoProposta(dados, res);
}

function atualizarGrafico(res, qtd) {
  const ctx = document.getElementById("costChart").getContext("2d");
  const dataValues = [
    +(res.custoMaterial * qtd).toFixed(2),
    +((res.custoEnergia + res.custoDepreciacao) * qtd).toFixed(2),
    +((res.custoPosProcessamento + res.custoRisco) * qtd).toFixed(2),
    +Math.max(0, res.lucroLiquido).toFixed(2)
  ];

  if (costChart) {
    costChart.data.datasets[0].data = dataValues;
    costChart.update();
    return;
  }

  costChart = new Chart(ctx, {
    type: "doughnut",
    data: {
      labels: ["Filamento", "Máquina & Energia", "Técnico & Risco", "Lucro Líquido"],
      datasets: [{
        data: dataValues,
        backgroundColor: ["#38bdf8", "#a78bfa", "#fbbf24", "#00e599"],
        borderWidth: 0
      }]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      cutout: "68%",
      plugins: {
        legend: {
          position: "right",
          labels: { color: "#9ca3af", font: { size: 11, family: "Inter" } }
        }
      }
    }
  });
}

function gerarTextoProposta(dados, res) {
  const escopo = dados.quantidade === 1 ? "1 unidade (Jogo Piloto)" : `${dados.quantidade} unidades (Lote)`;
  const texto =
`ORÇAMENTO — GGMAKER 3D
Cliente: ${dados.cliente}
Projeto: ${dados.peca}
Material: ${dados.material}
Quantidade: ${escopo}
Tempo de Máquina: ${dados.horas}h ${dados.minutos}min

Valor Unitário: ${formatBRL(res.precoUnitarioFinal)}
Valor Total: ${formatBRL(res.precoTotalFinal)}

*Peça fatiada com calibração de precisão em Bambu Lab A1. Validade da proposta: 7 dias.`;
  document.getElementById("proposta-texto").value = texto;
}

async function carregarHistorico() {
  const listEl = document.getElementById("history-list");
  const countEl = document.getElementById("hist-count");

  try {
    const resp = await fetch(`${API_BASE}/api/orcamentos`);
    const lista = await resp.json();
    countEl.textContent = lista.length;
    listEl.innerHTML = "";

    lista.forEach(item => {
      const div = document.createElement("div");
      div.className = "hist-card";
      div.innerHTML = `
        <div class="hist-info">
          <h4>${item.peca} (${item.quantidade}x)</h4>
          <p>${item.cliente} • ${item.material} • ${item.pesoGramas}g (${item.horas}h${item.minutos}m)</p>
        </div>
        <div class="hist-right">
          <span class="hist-price">${formatBRL(item.precoFinal)}</span>
          <button class="btn-del" onclick="deletarOrcamento(${item.id})">Excluir</button>
        </div>
      `;
      listEl.appendChild(div);
    });
  } catch (e) {
    listEl.innerHTML = `<p style="font-size:0.8rem;color:#9ca3af;">Inicie o servidor Java (<code>ApiServer.java</code>) para salvar e listar o histórico.</p>`;
  }
}

document.getElementById("btn-salvar").addEventListener("click", async () => {
  if (!ultimoResultado) return;
  const dados = lerFormulario();
  const payload = {
    cliente: dados.cliente,
    peca: dados.peca,
    material: dados.material,
    pesoGramas: dados.pesoGramas,
    horas: dados.horas,
    minutos: dados.minutos,
    quantidade: dados.quantidade,
    custoTotal: ultimoResultado.custoTotalLote,
    precoFinal: ultimoResultado.precoTotalFinal
  };

  try {
    await fetch(`${API_BASE}/api/orcamentos`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    carregarHistorico();
  } catch (e) {
    alert("Inicie o backend Java (ApiServer.java) para salvar no servidor!");
  }
});

window.deletarOrcamento = async (id) => {
  await fetch(`${API_BASE}/api/orcamentos?id=${id}`, { method: "DELETE" });
  carregarHistorico();
};

document.getElementById("btn-copiar").addEventListener("click", () => {
  const ta = document.getElementById("proposta-texto");
  ta.select();
  navigator.clipboard.writeText(ta.value);
  const btn = document.getElementById("btn-copiar");
  btn.textContent = "Copiado!";
  setTimeout(() => (btn.textContent = "Copiar Texto"), 1500);
});

document.getElementById("btn-pdf").addEventListener("click", () => window.print());

document.querySelectorAll(".preset-btn").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".preset-btn").forEach(b => b.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById("material").value = btn.dataset.mat;
    document.getElementById("precoKg").value = btn.dataset.preco;
    document.getElementById("perdaPercent").value = btn.dataset.perda;
    atualizarCalculo();
  });
});

document.querySelectorAll("input, select").forEach(el => {
  el.addEventListener("input", atualizarCalculo);
});

atualizarCalculo();
carregarHistorico();
