// Gera os grafos de fluxo de controle (GFC) do código ORIGINAL a partir de uma única definição.
// Saídas: grafo-<metodo>.svg (imagem) e grafo-<metodo>.drawio (fonte editável no diagrams.net).
// Também imprime N, E, P e V(G) calculados a partir das mesmas listas usadas no desenho.
// Uso: node diagramas/gerar-grafos.js
'use strict';
const fs = require('fs');
const path = require('path');

const R = 22; // raio dos nós

const grafos = [
  {
    id: 'abrirConexao',
    titulo: 'GFC – abrirConexao()  [original/original.java, L11–20]',
    nos: [
      { n: 1, x: 200, y: 60, txt: 'Entrada; L12 Connection conexao = null' },
      { n: 2, x: 200, y: 140, txt: 'L13–14 início do try; String url = "jdbc:mysql://..."' },
      { n: 3, x: 200, y: 220, txt: 'L15 conexao = DriverManager.getConnection(url)  [pode lançar]', pred: true },
      { n: 4, x: 340, y: 300, txt: 'L16–17 catch (Exception e) — erro ignorado' },
      { n: 5, x: 200, y: 380, txt: 'L19 return conexao  (Connection ou null)' },
      { n: 6, x: 200, y: 460, txt: 'Saída do método' },
    ],
    arestas: [
      { e: 1, de: 1, para: 2 },
      { e: 2, de: 2, para: 3 },
      { e: 3, de: 3, para: 5, rot: 'sucesso' },
      { e: 4, de: 3, para: 4, rot: 'exceção', exc: true },
      { e: 5, de: 4, para: 5 },
      { e: 6, de: 5, para: 6 },
    ],
    regioes: ['R1: 3→4→5 + 3→5', 'R2: região externa'],
  },
  {
    id: 'autenticar',
    legX: 570, W: 1080,
    titulo: 'GFC – autenticar(usuario, senha)  [original/original.java, L22–37]',
    nos: [
      { n: 1, x: 330, y: 60, txt: 'Entrada; L23 conexao = abrirConexao()  (chama o outro GFC)' },
      { n: 2, x: 330, y: 140, txt: 'L24–25 sql = concatenação de usuario e senha (SQL dinâmico)' },
      { n: 3, x: 330, y: 220, txt: 'L26–27 início do try; comando = conexao.createStatement()  [NPE se conexao nula]', pred: true },
      { n: 4, x: 330, y: 300, txt: 'L28 resultado = comando.executeQuery(sql)  [SQLException, ex.: aspa na senha]', pred: true },
      { n: 5, x: 330, y: 380, txt: 'L29 if (resultado.next())', pred: true },
      { n: 6, x: 470, y: 460, txt: 'L30–31 ultimoUsuario = getString("nome"); autenticado = true' },
      { n: 7, x: 180, y: 460, txt: 'L33–34 catch (Exception e) — erro ignorado' },
      { n: 8, x: 330, y: 540, txt: 'L36 return autenticado  (valor do ATRIBUTO)' },
      { n: 9, x: 330, y: 620, txt: 'Saída do método' },
    ],
    arestas: [
      { e: 1, de: 1, para: 2 },
      { e: 2, de: 2, para: 3 },
      { e: 3, de: 3, para: 4, rot: 'ok' },
      { e: 4, de: 3, para: 7, rot: 'exceção', exc: true, ctrl: [170, 250], lp: [196, 288], anc: 'end' },
      { e: 5, de: 4, para: 5, rot: 'ok' },
      { e: 6, de: 4, para: 7, rot: 'exceção', exc: true, lp: [246, 402], anc: 'start' },
      { e: 7, de: 5, para: 6, rot: 'true' },
      { e: 8, de: 5, para: 8, rot: 'false' },
      { e: 9, de: 6, para: 8 },
      { e: 10, de: 7, para: 8 },
      { e: 11, de: 8, para: 9 },
    ],
    regioes: ['R1: 3→4→7 + 3→7', 'R2: 4→5→8 + 4→7→8', 'R3: 5→6→8 + 5→8', 'R4: região externa'],
  },
];

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

function metricas(g) {
  const N = g.nos.length, E = g.arestas.length, P = 1;
  const saidas = {};
  g.arestas.forEach((a) => (saidas[a.de] = (saidas[a.de] || 0) + 1));
  const predicados = Object.values(saidas).filter((k) => k > 1).length; // nós com 2 saídas
  return { N, E, P, V: E - N + 2 * P, predicados, regioes: g.regioes.length };
}

// Ponto na borda do círculo, na direção de (tx,ty)
function borda(c, tx, ty) {
  const dx = tx - c.x, dy = ty - c.y, d = Math.hypot(dx, dy);
  return [c.x + (dx / d) * R, c.y + (dy / d) * R];
}

function svg(g) {
  const m = metricas(g);
  const no = Object.fromEntries(g.nos.map((n) => [n.n, n]));
  const W = g.W || 980, H = Math.max(...g.nos.map((n) => n.y)) + 150;
  const legX = g.legX || 470;
  let s = `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" font-family="Arial, Helvetica, sans-serif">\n`;
  s += `<rect width="100%" height="100%" fill="#ffffff"/>\n`;
  s += `<defs><marker id="seta" viewBox="0 0 10 10" refX="10" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#333"/></marker>`;
  s += `<marker id="setaExc" viewBox="0 0 10 10" refX="10" refY="5" markerWidth="8" markerHeight="8" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#c62828"/></marker></defs>\n`;
  s += `<text x="20" y="28" font-size="17" font-weight="bold" fill="#111">${esc(g.titulo)}</text>\n`;

  for (const a of g.arestas) {
    const A = no[a.de], B = no[a.para];
    const cor = a.exc ? '#c62828' : '#333';
    const extra = a.exc ? ' stroke-dasharray="7,5"' : '';
    const mk = a.exc ? 'setaExc' : 'seta';
    let d, lx, ly;
    if (a.ctrl) {
      const [cx, cy] = a.ctrl;
      const [x1, y1] = borda(A, cx, cy), [x2, y2] = borda(B, cx, cy);
      d = `M${x1.toFixed(1)},${y1.toFixed(1)} Q${cx},${cy} ${x2.toFixed(1)},${y2.toFixed(1)}`;
      lx = 0.25 * x1 + 0.5 * cx + 0.25 * x2; ly = 0.25 * y1 + 0.5 * cy + 0.25 * y2;
    } else {
      const [x1, y1] = borda(A, B.x, B.y), [x2, y2] = borda(B, A.x, A.y);
      d = `M${x1.toFixed(1)},${y1.toFixed(1)} L${x2.toFixed(1)},${y2.toFixed(1)}`;
      lx = (x1 + x2) / 2; ly = (y1 + y2) / 2;
    }
    s += `<path d="${d}" fill="none" stroke="${cor}" stroke-width="1.8"${extra} marker-end="url(#${mk})"/>\n`;
    if (a.lp) { lx = a.lp[0]; ly = a.lp[1]; }
    const rot = `e${a.e}` + (a.rot ? `: ${a.rot}` : '');
    const anchor = a.anc ? a.anc : lx < (A.x + B.x) / 2 - 1 || (a.ctrl && lx < A.x) ? 'end' : 'start';
    const ox = a.lp ? 0 : anchor === 'end' ? -6 : 6;
    s += `<text x="${(lx + ox).toFixed(1)}" y="${(ly + 4).toFixed(1)}" font-size="12" fill="${cor}" text-anchor="${anchor}">${esc(rot)}</text>\n`;
  }
  for (const n of g.nos) {
    const fill = n.pred ? '#fff3c4' : '#e8f0fe';
    const stroke = n.pred ? '#b8860b' : '#1a56db';
    s += `<circle cx="${n.x}" cy="${n.y}" r="${R}" fill="${fill}" stroke="${stroke}" stroke-width="2"/>`;
    s += `<text x="${n.x}" y="${n.y + 6}" font-size="16" font-weight="bold" text-anchor="middle" fill="#111">${n.n}</text>\n`;
  }
  // Legenda
  let y = 70;
  s += `<text x="${legX}" y="${y - 18}" font-size="13" font-weight="bold" fill="#111">Nós</text>\n`;
  for (const n of g.nos) {
    s += `<text x="${legX}" y="${y}" font-size="12" fill="#222"><tspan font-weight="bold">${n.n}</tspan>  ${esc(n.txt)}</text>\n`;
    y += 22;
  }
  y += 14;
  s += `<text x="${legX}" y="${y}" font-size="13" font-weight="bold" fill="#111">Convenções</text>\n`; y += 20;
  s += `<line x1="${legX}" y1="${y - 4}" x2="${legX + 40}" y2="${y - 4}" stroke="#333" stroke-width="1.8"/><text x="${legX + 50}" y="${y}" font-size="12">fluxo normal</text>\n`; y += 20;
  s += `<line x1="${legX}" y1="${y - 4}" x2="${legX + 40}" y2="${y - 4}" stroke="#c62828" stroke-width="1.8" stroke-dasharray="7,5"/><text x="${legX + 50}" y="${y}" font-size="12">aresta excepcional (desvio para o catch)</text>\n`; y += 20;
  s += `<circle cx="${legX + 10}" cy="${y - 4}" r="8" fill="#fff3c4" stroke="#b8860b" stroke-width="2"/><text x="${legX + 50}" y="${y}" font-size="12">nó predicado (if ou ponto que pode lançar exceção)</text>\n`; y += 28;
  s += `<text x="${legX}" y="${y}" font-size="13" font-weight="bold" fill="#111">Regiões</text>\n`; y += 20;
  for (const r of g.regioes) { s += `<text x="${legX}" y="${y}" font-size="12">${esc(r)}</text>\n`; y += 18; }
  const yb = H - 30;
  s += `<rect x="20" y="${yb - 22}" width="${W - 40}" height="34" fill="#f5f5f5" stroke="#bbb"/>`;
  s += `<text x="34" y="${yb}" font-size="14" fill="#111">N = ${m.N}   |   E = ${m.E}   |   P = ${m.P}   |   V(G) = E − N + 2P = ${m.E} − ${m.N} + 2 = ${m.V}   |   predicados + 1 = ${m.predicados + 1}   |   regiões = ${m.regioes}</text>\n`;
  s += `</svg>\n`;
  return s;
}

function drawio(g) {
  const m = metricas(g);
  let c = '<mxCell id="0"/><mxCell id="1" parent="0"/>';
  for (const n of g.nos) {
    const st = n.pred ? 'ellipse;whiteSpace=wrap;html=1;fillColor=#fff3c4;strokeColor=#b8860b;strokeWidth=2;fontStyle=1;fontSize=16;'
      : 'ellipse;whiteSpace=wrap;html=1;fillColor=#e8f0fe;strokeColor=#1a56db;strokeWidth=2;fontStyle=1;fontSize=16;';
    c += `<mxCell id="n${n.n}" value="${n.n}" style="${st}" vertex="1" parent="1"><mxGeometry x="${n.x - R}" y="${n.y - R}" width="${2 * R}" height="${2 * R}" as="geometry"/></mxCell>`;
  }
  for (const a of g.arestas) {
    const st = 'endArrow=block;html=1;fontSize=12;strokeWidth=2;' + (a.exc ? 'dashed=1;strokeColor=#c62828;fontColor=#c62828;' : 'strokeColor=#333333;') + (a.ctrl ? 'curved=1;' : '');
    const pts = a.ctrl ? `<Array as="points"><mxPoint x="${a.ctrl[0]}" y="${a.ctrl[1]}"/></Array>` : '';
    c += `<mxCell id="e${a.e}" value="${esc('e' + a.e + (a.rot ? ': ' + a.rot : ''))}" style="${st}" edge="1" parent="1" source="n${a.de}" target="n${a.para}"><mxGeometry relative="1" as="geometry">${pts}</mxGeometry></mxCell>`;
  }
  const leg = g.nos.map((n) => `<b>${n.n}</b>  ${esc(n.txt)}`).join('<br>') +
    `<br><br><b>Regiões:</b> ${g.regioes.map(esc).join('; ')}` +
    `<br><b>N = ${m.N} | E = ${m.E} | P = ${m.P} | V(G) = ${m.V}</b>`;
  c += `<mxCell id="leg" value="${esc(leg)}" style="text;html=1;align=left;verticalAlign=top;whiteSpace=wrap;fontSize=12;" vertex="1" parent="1"><mxGeometry x="${g.legX || 470}" y="40" width="500" height="${g.nos.length * 22 + 80}" as="geometry"/></mxCell>`;
  c += `<mxCell id="tit" value="${esc(g.titulo)}" style="text;html=1;fontStyle=1;fontSize=16;align=left;" vertex="1" parent="1"><mxGeometry x="20" y="0" width="700" height="30" as="geometry"/></mxCell>`;
  return `<mxfile host="gerar-grafos.js"><diagram id="${g.id}" name="${g.id}"><mxGraphModel dx="1000" dy="700" grid="1" gridSize="10" page="0"><root>${c}</root></mxGraphModel></diagram></mxfile>\n`;
}

for (const g of grafos) {
  const m = metricas(g);
  fs.writeFileSync(path.join(__dirname, `grafo-${g.id}.svg`), svg(g), 'utf8');
  fs.writeFileSync(path.join(__dirname, `grafo-${g.id}.drawio`), drawio(g), 'utf8');
  console.log(`${g.id}: N=${m.N} E=${m.E} P=${m.P} V(G)=E-N+2P=${m.V} | nos predicados=${m.predicados} -> V=${m.predicados + 1} | regioes=${m.regioes}`);
  for (const a of g.arestas) console.log(`   e${a.e}: ${a.de} -> ${a.para}${a.rot ? '  [' + a.rot + ']' : ''}`);
}
