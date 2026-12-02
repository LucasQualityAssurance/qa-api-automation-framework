#!/usr/bin/env bash
# Monta o site publicado no GitHub Pages a partir dos relatorios Allure de cada projeto.
#
# Entrada : <dir_artefatos>/allure-report-<projeto>/   (um diretorio por projeto, baixado do CI)
# Saida   : <dir_site>/index.html                      (painel com o resultado dos projetos)
#           <dir_site>/<projeto>/                       (relatorio Allure completo do projeto)
#           <dir_site>/<projeto>/badge.json             (badge dinamico lido pelo shields.io no README)
#
# Variaveis de ambiente usadas no painel: RUN_URL, COMMIT_SHA, COMMIT_URL, BRANCH
set -euo pipefail

ARTIFACTS_DIR="$1"
SITE_DIR="$2"
PROJECTS=(api-java api-java-cucumber)

mkdir -p "$SITE_DIR"
touch "$SITE_DIR/.nojekyll"

GENERATED_AT="$(TZ=America/Sao_Paulo date '+%d/%m/%Y %H:%M') (BRT)"
SHORT_SHA="${COMMIT_SHA:0:7}"
CARDS=""
OVERALL_OK=true

for project in "${PROJECTS[@]}"; do
  src="$ARTIFACTS_DIR/allure-report-$project"
  summary="$src/widgets/summary.json"

  if [[ -f "$summary" ]]; then
    cp -r "$src" "$SITE_DIR/$project"

    total=$(jq '.statistic.total' "$summary")
    passed=$(jq '.statistic.passed' "$summary")
    failed=$(jq '.statistic.failed + .statistic.broken' "$summary")
    skipped=$(jq '.statistic.skipped' "$summary")
    duration=$(jq '((.time.duration // 0) / 1000) | floor' "$summary")

    if [[ "$total" -gt 0 && "$failed" -eq 0 ]]; then
      state="ok";   label="Aprovado";  color="brightgreen"; message="$passed/$total aprovados"
    else
      state="fail"; label="Reprovado"; color="red";         message="$failed falha(s) de $total"
      OVERALL_OK=false
    fi
    report_link="<a class=\"button\" href=\"$project/\">Abrir relat&oacute;rio Allure</a>"
  else
    total="-"; passed="-"; failed="-"; skipped="-"; duration="-"
    state="none"; label="Sem relat&oacute;rio"; color="lightgrey"; message="sem relatorio"
    OVERALL_OK=false
    mkdir -p "$SITE_DIR/$project"
    report_link="<span class=\"muted\">O relat&oacute;rio n&atilde;o foi gerado nesta execu&ccedil;&atilde;o.</span>"
  fi

  # Badge dinamico (https://shields.io/badges/endpoint-badge)
  jq -n --arg label "$project" --arg message "$message" --arg color "$color" \
    '{schemaVersion: 1, label: $label, message: $message, color: $color}' > "$SITE_DIR/$project/badge.json"

  CARDS+="
      <article class=\"card $state\">
        <header>
          <h2>$project</h2>
          <span class=\"status $state\">$label</span>
        </header>
        <dl>
          <div><dt>Total</dt><dd>$total</dd></div>
          <div><dt>Aprovados</dt><dd>$passed</dd></div>
          <div><dt>Falhas</dt><dd>$failed</dd></div>
          <div><dt>Ignorados</dt><dd>$skipped</dd></div>
          <div><dt>Dura&ccedil;&atilde;o</dt><dd>${duration}s</dd></div>
        </dl>
        $report_link
      </article>"
done

if $OVERALL_OK; then
  OVERALL="<span class=\"status ok\">Todos os projetos aprovados</span>"
else
  OVERALL="<span class=\"status fail\">H&aacute; projetos com falha</span>"
fi

cat > "$SITE_DIR/index.html" <<HTML
<!doctype html>
<html lang="pt-BR">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Resultados do CI</title>
  <style>
    :root { --bg:#f6f7f9; --card:#fff; --text:#1f2328; --muted:#59636e; --border:#d1d9e0;
            --ok:#1a7f37; --ok-bg:#dafbe1; --fail:#cf222e; --fail-bg:#ffebe9; --none-bg:#eaeef2; --link:#0969da; }
    @media (prefers-color-scheme: dark) {
      :root { --bg:#0d1117; --card:#161b22; --text:#e6edf3; --muted:#9198a1; --border:#30363d;
              --ok:#3fb950; --ok-bg:#12261e; --fail:#f85149; --fail-bg:#2d1416; --none-bg:#21262d; --link:#4493f8; }
    }
    * { box-sizing: border-box; }
    body { margin:0; background:var(--bg); color:var(--text);
           font-family: -apple-system, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; line-height:1.5; }
    main { max-width: 960px; margin: 0 auto; padding: 32px 16px; }
    h1 { margin: 0 0 4px; font-size: 1.75rem; }
    p.meta { margin: 0 0 24px; color: var(--muted); }
    a { color: var(--link); }
    .grid { display:grid; gap:16px; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); margin-top:16px; }
    .card { background:var(--card); border:1px solid var(--border); border-radius:12px; padding:20px; border-top-width:4px; }
    .card.ok { border-top-color: var(--ok); } .card.fail { border-top-color: var(--fail); } .card.none { border-top-color: var(--border); }
    .card header { display:flex; justify-content:space-between; align-items:center; gap:8px; }
    .card h2 { margin:0; font-size:1.15rem; font-family: ui-monospace, Consolas, monospace; }
    .status { display:inline-block; padding:2px 10px; border-radius:999px; font-size:.85rem; font-weight:600; }
    .status.ok { color:var(--ok); background:var(--ok-bg); } .status.fail { color:var(--fail); background:var(--fail-bg); }
    .status.none { color:var(--muted); background:var(--none-bg); }
    dl { display:grid; grid-template-columns: repeat(5, 1fr); gap:8px; margin:20px 0; }
    dl div { text-align:center; } dt { font-size:.75rem; color:var(--muted); } dd { margin:0; font-size:1.25rem; font-weight:600; }
    .button { display:inline-block; padding:8px 14px; border-radius:8px; border:1px solid var(--border); text-decoration:none; font-weight:600; }
    .muted { color: var(--muted); }
    footer { margin-top:32px; color:var(--muted); font-size:.875rem; }
  </style>
</head>
<body>
  <main>
    <h1>Resultados do CI</h1>
    <p class="meta">QA API Automation Framework &middot; Swagger Petstore</p>
    $OVERALL
    <section class="grid">$CARDS
    </section>
    <footer>
      Execu&ccedil;&atilde;o: <a href="$RUN_URL">ver no GitHub Actions</a> &middot;
      Commit: <a href="$COMMIT_URL">$SHORT_SHA</a> ($BRANCH) &middot;
      Gerado em $GENERATED_AT
    </footer>
  </main>
</body>
</html>
HTML

echo "Site gerado em $SITE_DIR"
