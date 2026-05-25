package planning;

import java.util.*;
import java.io.*;

/**
 * Génère le rapport HTML interactif avec stepper pas-à-pas.
 */
public class HtmlGenerator {

    private static final Map<String, String> BLOC_COLORS_HTML = new LinkedHashMap<>();
    static {
        BLOC_COLORS_HTML.put("A", "#ef4444");
        BLOC_COLORS_HTML.put("B", "#22c55e");
        BLOC_COLORS_HTML.put("C", "#3b82f6");
        BLOC_COLORS_HTML.put("D", "#eab308");
        BLOC_COLORS_HTML.put("E", "#a855f7");
        BLOC_COLORS_HTML.put("F", "#06b6d4");
    }

    // ── SVG mini pour les cartes état ──────────────────────────
    public static String mondeSvgMini(Set<String> faits) {
        Map<String, List<String>> piles  = WorldState.extrairePiles(faits);
        Map<String, String>       tenus  = WorldState.extraireTenus(faits);
        List<String>              bases  = new ArrayList<>(piles.keySet());
        int hmax = piles.values().stream().mapToInt(List::size).max().orElse(1);

        int cw    = 80;
        int w     = Math.max(bases.size() * cw + 40, 200);
        int hSvg  = 60 + hmax * 60 + 50 + (tenus.isEmpty() ? 0 : 60);

        StringBuilder sb = new StringBuilder();
        sb.append("<svg width=\"").append(w).append("\" height=\"").append(hSvg)
          .append("\" xmlns=\"http://www.w3.org/2000/svg\">");

        for (int ci = 0; ci < bases.size(); ci++) {
            String base = bases.get(ci);
            List<String> pile = piles.get(base);
            int cx = 20 + ci * cw + cw / 2;
            for (int ri = 0; ri < pile.size(); ri++) {
                String bloc  = pile.get(ri);
                int    cy    = 30 + (hmax - 1 - ri) * 60;
                String color = BLOC_COLORS_HTML.getOrDefault(bloc, "#888");
                sb.append("<rect x=\"").append(cx - 26).append("\" y=\"").append(cy)
                  .append("\" width=\"52\" height=\"46\" rx=\"9\" fill=\"").append(color)
                  .append("\" stroke=\"rgba(255,255,255,.18)\" stroke-width=\"1.5\"/>")
                  .append("<text x=\"").append(cx).append("\" y=\"").append(cy + 30)
                  .append("\" text-anchor=\"middle\" font-family=\"monospace\" ")
                  .append("font-weight=\"900\" font-size=\"20\" fill=\"white\">").append(bloc).append("</text>");
            }
        }

        int tableY = 30 + hmax * 60;
        sb.append("<rect x=\"0\" y=\"").append(tableY)
          .append("\" width=\"").append(w).append("\" height=\"6\" rx=\"3\" fill=\"#334155\"/>");

        if (!tenus.isEmpty()) {
            int ty = tableY + 20;
            sb.append("<text x=\"10\" y=\"").append(ty + 20)
              .append("\" font-family=\"monospace\" font-size=\"13\" fill=\"#94a3b8\">Tenus :</text>");
            int tx = 80;
            for (Map.Entry<String, String> e : tenus.entrySet()) {
                String r     = e.getKey();
                String bloc  = e.getValue();
                String color = BLOC_COLORS_HTML.getOrDefault(bloc, "#888");
                String rcol  = r.contains("1") ? "#3b82f6" : "#a855f7";
                sb.append("<text x=\"").append(tx).append("\" y=\"").append(ty + 20)
                  .append("\" font-family=\"monospace\" font-size=\"12\" fill=\"").append(rcol).append("\">")
                  .append(r).append("</text>")
                  .append("<rect x=\"").append(tx + 90).append("\" y=\"").append(ty + 4)
                  .append("\" width=\"40\" height=\"32\" rx=\"6\" fill=\"").append(color).append("\"/>")
                  .append("<text x=\"").append(tx + 110).append("\" y=\"").append(ty + 24)
                  .append("\" text-anchor=\"middle\" font-family=\"monospace\" ")
                  .append("font-weight=\"800\" font-size=\"16\" fill=\"white\">").append(bloc).append("</text>");
                tx += 170;
            }
        }

        sb.append("</svg>");
        return sb.toString();
    }

    // ── Données JSON pour le stepper ───────────────────────────
    public static String construireStepperJson(List<Action> plan, Set<String> faitsInit) {
        StringBuilder json = new StringBuilder("[");
        Set<String> faits = new HashSet<>(faitsInit);

        // Étape 0 : état initial
        json.append(etatVersJson(faits, null,
            "Etat initial — avant toute action",
            "Robot1 tient A et Robot2 tient B (contrainte : ne peut pas poser B). C, D, E, F sont sur la table.",
            null));

        for (int i = 0; i < plan.size(); i++) {
            Action a  = plan.get(i);
            faits     = new HashSet<>(a.appliquer(faits));
            String badge = a.estCooperative ? "coop" : (a.agent.contains("1") ? "r1" : "r2");
            boolean isLast = (i == plan.size() - 1);
            String label = "Etape " + (i + 1) + " — " + a.nom + (isLast ? " — Etat final OK" : "");
            json.append(",\n").append(etatVersJson(faits, a, label, a.description, badge));
        }

        json.append("]");
        return json.toString();
    }

    private static String etatVersJson(Set<String> faits, Action action,
                                        String label, String desc, String badge) {
        Map<String, List<String>> piles = WorldState.extrairePiles(faits);
        Map<String, String>       tenus = WorldState.extraireTenus(faits);

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"label\":\"").append(escJson(label)).append("\",");
        sb.append("\"agent\":").append(action == null ? "null" : "\"" + action.agent + "\"").append(",");
        sb.append("\"actionName\":").append(action == null ? "null" : "\"" + escJson(action.nom) + "\"").append(",");
        sb.append("\"badge\":").append(badge == null ? "null" : "\"" + badge + "\"").append(",");
        sb.append("\"desc\":\"").append(escJson(desc)).append("\",");

        // Piles
        sb.append("\"piles\":{");
        boolean firstPile = true;
        for (Map.Entry<String, List<String>> e : piles.entrySet()) {
            if (!firstPile) sb.append(",");
            firstPile = false;
            sb.append("\"").append(e.getKey()).append("\":[");
            for (int i = 0; i < e.getValue().size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(e.getValue().get(i)).append("\"");
            }
            sb.append("]");
        }
        sb.append("},");

        // Tenus
        sb.append("\"held\":{");
        boolean firstHeld = true;
        for (Map.Entry<String, String> e : tenus.entrySet()) {
            if (!firstHeld) sb.append(",");
            firstHeld = false;
            sb.append("\"").append(e.getKey()).append("\":\"").append(e.getValue()).append("\"");
        }
        sb.append("},");

        // STRIPS
        sb.append("\"preconditions\":").append(listToJson(action == null ? new ArrayList<>() : action.preconditions)).append(",");
        sb.append("\"adds\":").append(listToJson(action == null ? new ArrayList<>() : action.ajouts)).append(",");
        sb.append("\"dels\":").append(listToJson(action == null ? new ArrayList<>() : action.suppressions));

        sb.append("}");
        return sb.toString();
    }

    private static String listToJson(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escJson(list.get(i))).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    private static String escJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    // ── Génération HTML complète ────────────────────────────────
    public static void generer(Set<String> faitsInit, Set<String> faitsFinal,
                                List<String> buts, List<Action> plan, boolean succes,
                                String outputPath) throws IOException {

        String svgI = mondeSvgMini(faitsInit);
        String svgF = mondeSvgMini(faitsFinal);
        String stepperJson = construireStepperJson(plan, faitsInit);

        long nCoop = plan.stream().filter(a -> a.estCooperative).count();
        long nR1   = plan.stream().filter(a -> a.agent.equals("Robot1")).count();
        long nR2   = plan.stream().filter(a -> a.agent.equals("Robot2")).count();

        // Timeline
        StringBuilder tlR1 = new StringBuilder();
        StringBuilder tlR2 = new StringBuilder();
        for (Action a : plan) {
            String coopCell = "<div title=\"" + escHtml(a.nom) + "\" style=\"width:38px;height:30px;" +
                "background:linear-gradient(135deg,#f97316,#eab308);border-radius:7px;" +
                "display:flex;align-items:center;justify-content:center;color:white;font-size:16px\">*</div>";
            String r1Cell = "<div title=\"" + escHtml(a.nom) + "\" style=\"width:38px;height:30px;" +
                "background:#1d4ed8;border-radius:7px;display:flex;align-items:center;" +
                "justify-content:center;color:white\">R1</div>";
            String r2Cell = "<div title=\"" + escHtml(a.nom) + "\" style=\"width:38px;height:30px;" +
                "background:#7c3aed;border-radius:7px;display:flex;align-items:center;" +
                "justify-content:center;color:white\">R2</div>";
            String idle = "<div style=\"width:38px;height:30px;background:#0f172a;border-radius:7px;" +
                "display:flex;align-items:center;justify-content:center;color:#1e3a5f\">·</div>";
            if (a.estCooperative) { tlR1.append(coopCell); tlR2.append(coopCell); }
            else if (a.agent.equals("Robot1")) { tlR1.append(r1Cell); tlR2.append(idle); }
            else { tlR1.append(idle); tlR2.append(r2Cell); }
        }

        // Lignes du tableau plan
        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < plan.size(); i++) {
            Action a = plan.get(i);
            String agentHtml, modeHtml;
            if (a.estCooperative) {
                agentHtml = "<span style=\"background:linear-gradient(135deg,#f97316,#eab308);" +
                    "color:white;padding:3px 12px;border-radius:20px;font-weight:700;font-size:12px\">Robot1 + Robot2</span>";
                modeHtml  = "<span style=\"background:rgba(249,115,22,.15);color:#f97316;" +
                    "padding:2px 10px;border-radius:20px;font-size:11px\">coopération</span>";
            } else if (a.agent.contains("1")) {
                agentHtml = "<span style=\"background:#1e3a5f;color:#60a5fa;padding:3px 12px;" +
                    "border-radius:20px;font-weight:700;font-size:12px\">Robot1</span>";
                modeHtml  = "<span style=\"color:#475569;font-size:11px\">solo</span>";
            } else {
                agentHtml = "<span style=\"background:#2d1b69;color:#c084fc;padding:3px 12px;" +
                    "border-radius:20px;font-weight:700;font-size:12px\">Robot2</span>";
                modeHtml  = "<span style=\"color:#475569;font-size:11px\">solo</span>";
            }
            String t = a.nom.startsWith("EmpilerSurTenu") ? "EmpilerSurTenu" :
                       a.nom.startsWith("Empiler")        ? "Empiler" :
                       a.nom.startsWith("Depiler")        ? "Depiler" :
                       a.nom.startsWith("Prendre")        ? "Prendre" : "Poser";
            String tbg = switch(t) {
                case "EmpilerSurTenu" -> "linear-gradient(135deg,#f97316,#eab308)";
                case "Empiler"        -> "#166534";
                case "Depiler"        -> "#713f12";
                case "Prendre"        -> "#1e3a5f";
                default               -> "#4a1d96";
            };
            rows.append("<tr style=\"border-bottom:1px solid #0f172a\">")
                .append("<td style=\"padding:10px 14px;color:#475569;font-family:monospace;font-size:13px\">").append(i+1).append("</td>")
                .append("<td style=\"padding:10px 14px\">").append(agentHtml).append("</td>")
                .append("<td style=\"padding:10px 14px;font-family:monospace;font-size:13px;color:#e2e8f0\">").append(escHtml(a.nom)).append("</td>")
                .append("<td style=\"padding:10px 14px\"><span style=\"background:").append(tbg)
                .append(";color:white;padding:3px 10px;border-radius:5px;font-size:11px\">").append(t).append("</span></td>")
                .append("<td style=\"padding:10px 14px\">").append(modeHtml).append("</td>")
                .append("<td style=\"padding:10px 14px;color:#64748b;font-size:11px;font-style:italic\">").append(escHtml(a.description)).append("</td>")
                .append("</tr>");
        }

        // Buts
        StringBuilder butsHtml = new StringBuilder();
        for (String b : buts) {
            boolean ok = faitsFinal.contains(b);
            butsHtml.append("<div style=\"color:").append(ok ? "#22c55e" : "#ef4444")
                    .append(";padding:5px 0;font-family:monospace\">")
                    .append(ok ? "OK  " : "FAIL").append("  ").append(escHtml(b)).append("</div>");
        }

        String bannerColor = succes ? "#22c55e" : "#ef4444";
        String bannerText  = succes ? "SUCCÈS — Coopération active réussie !" : "ÉCHEC";

        String html = buildHtml(svgI, svgF, stepperJson,
            String.valueOf(plan.size()), String.valueOf(nCoop),
            nR1 + "+" + nR2, succes,
            tlR1.toString(), tlR2.toString(), rows.toString(),
            butsHtml.toString(), bannerColor, bannerText);

        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(outputPath), "UTF-8"))) {
            pw.print(html);
        }
    }

    private static String escHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String buildHtml(String svgI, String svgF, String stepperJson,
                                     String nTotal, String nCoop, String nRobots,
                                     boolean succes,
                                     String tlR1, String tlR2, String rows,
                                     String butsHtml, String bannerColor, String bannerText) {
        return "<!DOCTYPE html>\n<html lang=\"fr\">\n<head>\n" +
        "<meta charset=\"UTF-8\">\n" +
        "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n" +
        "<title>Coopération Active — Multi-Agent Blocks World</title>\n" +
"<style>\n" +
"@import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700;800&display=swap');\n" +

"*{margin:0;padding:0;box-sizing:border-box}\n" +

"body{\n" +
"font-family:'Inter',sans-serif;\n" +
"background:\n" +
"radial-gradient(circle at top left,#2563eb22,transparent 30%),\n" +
"radial-gradient(circle at bottom right,#7c3aed22,transparent 30%),\n" +
"#0f172a;\n" +
"color:#f8fafc;\n" +
"min-height:100vh;\n" +
"}\n" +

".hero{\n" +
"text-align:center;\n" +
"padding:80px 20px 50px;\n" +
"}\n" +

".hero h1{\n" +
"font-size:4rem;\n" +
"font-weight:800;\n" +
"background:linear-gradient(90deg,#60a5fa,#a78bfa,#f472b6);\n" +
"-webkit-background-clip:text;\n" +
"-webkit-text-fill-color:transparent;\n" +
"margin-bottom:15px;\n" +
"}\n" +

".hero p{\n" +
"color:#94a3b8;\n" +
"font-size:1rem;\n" +
"}\n" +

".wrap{\n" +
"max-width:1400px;\n" +
"margin:auto;\n" +
"padding:20px;\n" +
"}\n" +

".stats{\n" +
"display:grid;\n" +
"grid-template-columns:repeat(auto-fit,minmax(220px,1fr));\n" +
"gap:20px;\n" +
"margin:40px auto;\n" +
"max-width:1400px;\n" +
"padding:0 20px;\n" +
"}\n" +

".stat{\n" +
"background:rgba(255,255,255,0.05);\n" +
"backdrop-filter:blur(14px);\n" +
"border:1px solid rgba(255,255,255,0.08);\n" +
"border-radius:24px;\n" +
"padding:28px;\n" +
"box-shadow:0 10px 40px rgba(0,0,0,.25);\n" +
"transition:.3s;\n" +
"}\n" +

".stat:hover{\n" +
"transform:translateY(-6px);\n" +
"border-color:#60a5fa;\n" +
"}\n" +

".sv{\n" +
"font-size:3rem;\n" +
"font-weight:800;\n" +
"}\n" +

".sl{\n" +
"margin-top:10px;\n" +
"font-size:.85rem;\n" +
"color:#94a3b8;\n" +
"text-transform:uppercase;\n" +
"letter-spacing:1px;\n" +
"}\n" +

".grid2{\n" +
"display:grid;\n" +
"grid-template-columns:1fr 1fr;\n" +
"gap:24px;\n" +
"max-width:1400px;\n" +
"margin:auto;\n" +
"padding:20px;\n" +
"}\n" +

".card{\n" +
"background:rgba(255,255,255,0.05);\n" +
"backdrop-filter:blur(18px);\n" +
"border:1px solid rgba(255,255,255,0.08);\n" +
"border-radius:28px;\n" +
"padding:30px;\n" +
"box-shadow:0 10px 40px rgba(0,0,0,.25);\n" +
"transition:.3s;\n" +
"}\n" +

".card:hover{\n" +
"transform:translateY(-4px);\n" +
"}\n" +

".ct{\n" +
"font-size:.8rem;\n" +
"font-weight:700;\n" +
"letter-spacing:2px;\n" +
"text-transform:uppercase;\n" +
"color:#60a5fa;\n" +
"margin-bottom:20px;\n" +
"}\n" +

".stepper-card{\n" +
"background:rgba(255,255,255,0.05);\n" +
"backdrop-filter:blur(18px);\n" +
"border:1px solid rgba(255,255,255,0.08);\n" +
"border-radius:30px;\n" +
"padding:35px;\n" +
"box-shadow:0 10px 40px rgba(0,0,0,.25);\n" +
"}\n" +

".step-dot{\n" +
"width:14px;\n" +
"height:14px;\n" +
"border-radius:50%;\n" +
"background:#334155;\n" +
"border:none;\n" +
"cursor:pointer;\n" +
"transition:.3s;\n" +
"}\n" +

".step-dot.active{\n" +
"background:#60a5fa;\n" +
"transform:scale(1.3);\n" +
"box-shadow:0 0 20px #60a5fa;\n" +
"}\n" +

".nav-btn{\n" +
"background:linear-gradient(135deg,#2563eb,#7c3aed);\n" +
"border:none;\n" +
"padding:12px 24px;\n" +
"border-radius:14px;\n" +
"color:white;\n" +
"font-weight:600;\n" +
"cursor:pointer;\n" +
"transition:.3s;\n" +
"}\n" +

".nav-btn:hover{\n" +
"transform:translateY(-2px) scale(1.03);\n" +
"box-shadow:0 10px 25px rgba(96,165,250,.35);\n" +
"}\n" +

".scene-panel,.action-panel{\n" +
"background:#111827;\n" +
"border-radius:24px;\n" +
"padding:25px;\n" +
"border:1px solid rgba(255,255,255,.05);\n" +
"}\n" +

".scene-panel-title{\n" +
"font-size:.8rem;\n" +
"font-weight:700;\n" +
"letter-spacing:2px;\n" +
"text-transform:uppercase;\n" +
"margin-bottom:20px;\n" +
"color:#60a5fa;\n" +
"}\n" +

".action-name{\n" +
"font-size:1rem;\n" +
"font-weight:700;\n" +
"margin-top:12px;\n" +
"color:#fff;\n" +
"}\n" +

".action-desc{\n" +
"color:#94a3b8;\n" +
"line-height:1.7;\n" +
"margin-top:10px;\n" +
"}\n" +

".agent-badge{\n" +
"display:inline-flex;\n" +
"padding:8px 16px;\n" +
"border-radius:999px;\n" +
"font-size:.8rem;\n" +
"font-weight:700;\n" +
"}\n" +

".badge-r1{background:#2563eb22;color:#60a5fa}\n" +
".badge-r2{background:#7c3aed22;color:#c084fc}\n" +
".badge-coop{background:#f59e0b22;color:#fbbf24}\n" +

"table{\n" +
"width:100%;\n" +
"border-collapse:collapse;\n" +
"}\n" +

"thead{\n" +
"background:#111827;\n" +
"}\n" +

"th,td{\n" +
"padding:18px;\n" +
"text-align:left;\n" +
"}\n" +

"tbody tr{\n" +
"border-bottom:1px solid rgba(255,255,255,.05);\n" +
"transition:.2s;\n" +
"}\n" +

"tbody tr:hover{\n" +
"background:rgba(255,255,255,.03);\n" +
"}\n" +

".final-box{\n" +
"padding:35px;\n" +
"border-radius:28px;\n" +
"font-size:1.5rem;\n" +
"font-weight:800;\n" +
"text-align:center;\n" +
"backdrop-filter:blur(16px);\n" +
"box-shadow:0 10px 40px rgba(0,0,0,.25);\n" +
"}\n" +

"@media(max-width:900px){\n" +
".grid2,.step-body{grid-template-columns:1fr;}\n" +
".hero h1{font-size:2.5rem;}\n" +
"}\n" +

"</style>\n</head>\n<body>\n\n" +

        "<div class=\"hero\">\n" +
        "<h1>COOPÉRATION ACTIVE</h1>\n" +
        "<p style=\"color:#f97316;font-family:'Fira Code',monospace;font-size:.85rem;margin-top:8px;opacity:.8\">" +
        "EmpilerSurTenu — BFS Joint — Multi-Agent STRIPS</p>\n" +
        "<p style=\"color:#1e3a5f;margin-top:6px;font-size:.8rem;font-family:'Fira Code',monospace\">" +
        "USTHB · M1 SII · Technologie des Agents · 2025-2026</p>\n" +
        "<div class=\"badges\">\n" +
        "<span class=\"badge\" style=\"color:#f97316;border-color:#f97316;background:rgba(249,115,22,.08)\">6 BLOCS</span>\n" +
        "<span class=\"badge\" style=\"color:#3b82f6;border-color:#3b82f6;background:rgba(59,130,246,.08)\">2 ROBOTS</span>\n" +
        "<span class=\"badge\" style=\"color:#eab308;border-color:#eab308;background:rgba(234,179,8,.08)\">EmpilerSurTenu</span>\n" +
        "<span class=\"badge\" style=\"color:#22c55e;border-color:#22c55e;background:rgba(34,197,94,.08)\">BFS JOINT</span>\n" +
        "<span class=\"badge\" style=\"color:#a855f7;border-color:#a855f7;background:rgba(168,85,247,.08)\">COOP FORCÉE</span>\n" +
        "</div></div>\n\n" +

        "<div class=\"stats\">\n" +
        "<div class=\"stat\"><div class=\"sv\" style=\"color:#f97316\">" + nTotal + "</div><div class=\"sl\">Actions totales</div></div>\n" +
        "<div class=\"stat\"><div class=\"sv\" style=\"color:#eab308\">" + nCoop + "</div><div class=\"sl\">Coopératives</div></div>\n" +
        "<div class=\"stat\"><div class=\"sv\" style=\"color:#3b82f6\">" + nRobots + "</div><div class=\"sl\">Solo R1 + R2</div></div>\n" +
        "<div class=\"stat\"><div class=\"sv\" style=\"color:" + bannerColor + "\">" + (succes ? "OK" : "FAIL") + "</div>" +
        "<div class=\"sl\">" + (succes ? "Succès" : "Échec") + "</div></div>\n</div>\n\n" +

        "<div class=\"coop-explain\"><div class=\"coop-box\">\n" +
        "<h2 style=\"font-family:'Fira Code',monospace;font-size:1rem;font-weight:600;color:#f97316;margin-bottom:14px\">" +
        "NOUVELLE ACTION STRIPS — EmpilerSurTenu(R_poseur, X, R_teneur, Y)</h2>\n" +
        "<p style=\"color:#d1d5db;font-size:.9rem;line-height:1.7\">" +
        "R_poseur tient X et R_teneur tient Y simultanément. " +
        "R_poseur pose X sur Y que R_teneur maintient en l'air — synchronisation physique directe.</p>\n" +
        "<div class=\"strips-block\">" +
        "<span style=\"color:#f97316\">Préconditions :</span> " +
        "<span style=\"color:#60a5fa\">tient(R_poseur, X)</span> AND <span style=\"color:#60a5fa\">tient(R_teneur, Y)</span><br>" +
        "<span style=\"color:#f97316\">Ajouts        :</span> " +
        "<span style=\"color:#22c55e\">sur(X,Y)</span>, <span style=\"color:#22c55e\">surTable(Y)</span>, " +
        "<span style=\"color:#22c55e\">libre(X)</span>, <span style=\"color:#22c55e\">mainVide(R_poseur)</span>, " +
        "<span style=\"color:#22c55e\">mainVide(R_teneur)</span><br>" +
        "<span style=\"color:#f97316\">Suppressions  :</span> " +
        "<span style=\"color:#ef4444\">tient(R_poseur,X)</span>, <span style=\"color:#ef4444\">tient(R_teneur,Y)</span>" +
        "</div></div></div>\n\n" +

        // STEPPER
        "<div class=\"stepper-wrap\"><div class=\"stepper-card\">\n" +
        "<div class=\"ct\">Exécution pas à pas — visualisation interactive</div>\n" +
        "<div class=\"step-nav\">\n" +
        "<button class=\"nav-btn\" id=\"prev-btn\" onclick=\"go(-1)\">Préc.</button>\n" +
        "<div style=\"flex:1;display:flex;flex-direction:column;align-items:center;gap:10px\">\n" +
        "<div class=\"step-dots\" id=\"dots\"></div>\n" +
        "<div class=\"step-title-bar\" id=\"step-title\"></div>\n" +
        "</div>\n" +
        "<button class=\"nav-btn\" id=\"next-btn\" onclick=\"go(1)\">Suiv.</button>\n" +
        "</div>\n" +
        "<div class=\"step-counter\" id=\"step-counter\">Étape 0 / 0</div>\n" +
        "<div class=\"step-body\">\n" +
        "<div class=\"scene-panel\"><div class=\"scene-panel-title\">État du monde</div>\n" +
        "<svg id=\"scene-svg\" width=\"100%\" viewBox=\"0 0 500 210\" xmlns=\"http://www.w3.org/2000/svg\"></svg>\n" +
        "</div>\n" +
        "<div class=\"action-panel\"><div class=\"scene-panel-title\">Action STRIPS</div>\n" +
        "<div id=\"action-content\" style=\"flex:1\"></div>\n" +
        "</div></div>\n" +
        "<div class=\"keyboard-hint\">Flèches clavier : navigation rapide</div>\n" +
        "</div></div>\n\n" +

        // États initial / final
        "<div class=\"grid2\">\n" +
        "<div class=\"card\"><div class=\"ct\">État Initial — coopération forcée</div>\n" +
        "<div style=\"overflow-x:auto;min-height:120px\">" + svgI + "</div>\n" +
        "<p style=\"color:#334155;font-size:12px;margin-top:14px;font-family:'Fira Code',monospace\">" +
        "Robot2 tient B et NE PEUT PAS le reposer</p></div>\n" +
        "<div class=\"card\"><div class=\"ct\">État Final</div>\n" +
        "<div style=\"overflow-x:auto;min-height:120px\">" + svgF + "</div>\n" +
        "<p style=\"color:#334155;font-size:12px;margin-top:14px;font-family:'Fira Code',monospace\">" +
        "Pile A-B (coop) + pile C-D-E (solo)</p></div></div>\n\n" +

        // Timeline
        "<div class=\"wrap\" style=\"margin-bottom:20px\"><div class=\"card\">\n" +
        "<div class=\"ct\">Timeline</div>\n" +
        "<div class=\"tl-row\"><div class=\"tl-label\" style=\"color:#60a5fa\">Robot1</div>" +
        "<div class=\"tl-cells\">" + tlR1 + "</div></div>\n" +
        "<div class=\"tl-row\"><div class=\"tl-label\" style=\"color:#c084fc\">Robot2</div>" +
        "<div class=\"tl-cells\">" + tlR2 + "</div></div>\n" +
        "</div></div>\n\n" +

        // Tableau plan
        "<div class=\"wrap\" style=\"margin-bottom:20px\"><div class=\"card\">\n" +
        "<div class=\"ct\">Plan Joint Entrelacé</div>\n" +
        "<div style=\"overflow-x:auto\"><table>\n" +
        "<thead><tr><th>#</th><th>Agent</th><th>Action</th><th>Type</th><th>Mode</th><th>Description</th></tr></thead>\n" +
        "<tbody>" + rows + "</tbody></table></div></div></div>\n\n" +

        // Buts
        "<div class=\"wrap\" style=\"margin-bottom:20px\"><div class=\"card\">\n" +
        "<div class=\"ct\">Vérification des Buts</div>\n" +
        "<div style=\"display:flex;flex-wrap:wrap;gap:4px\">" + butsHtml + "</div>\n" +
        "</div></div>\n\n" +

        // Bannière finale
        "<div class=\"final\"><div class=\"final-box\" style=\"color:" + bannerColor +
        ";border-color:" + bannerColor + ";background:" +
        (succes ? "rgba(34,197,94,.05)" : "rgba(239,68,68,.05)") + "\">" +
        bannerText + "</div></div>\n\n" +

        "<div style=\"text-align:center;color:#0f172a;font-size:11px;padding:50px 20px;" +
        "font-family:'Fira Code',monospace\">Planificateur BFS Joint · EmpilerSurTenu · USTHB 2025-2026</div>\n\n" +

        // Script stepper
        "<script>\n" +
        "const BLOC_COLORS={A:\"#ef4444\",B:\"#22c55e\",C:\"#3b82f6\",D:\"#eab308\",E:\"#a855f7\",F:\"#06b6d4\"};\n" +
        "const BW=52,BH=40,TABLE_Y=155,GAP=88;\n" +
        "const steps=" + stepperJson + ";\n" +
        "let cur=0;\n" +
        "function renderSVG(s){\n" +
        "  const svg=document.getElementById(\"scene-svg\");\n" +
        "  const bases=Object.keys(s.piles).sort();\n" +
        "  const n=bases.length;\n" +
        "  const totalUsed=n*GAP;\n" +
        "  const startX=n>0?(500-totalUsed)/2+(GAP-BW)/2:60;\n" +
        "  let h=\"\";\n" +
        "  h+=`<line x1=\"10\" y1=\"${TABLE_Y+BH}\" x2=\"490\" y2=\"${TABLE_Y+BH}\" stroke=\"#1e3a5f\" stroke-width=\"1\"/>`;\n" +
        "  h+=`<text x=\"250\" y=\"${TABLE_Y+BH+16}\" text-anchor=\"middle\" font-size=\"11\" fill=\"#334155\" font-family=\"monospace\">table</text>`;\n" +
        "  bases.forEach((base,i)=>{\n" +
        "    const pile=s.piles[base];\n" +
        "    const x=startX+i*GAP;\n" +
        "    pile.forEach((blk,ri)=>{\n" +
        "      const y=TABLE_Y-ri*(BH+5);\n" +
        "      const col=BLOC_COLORS[blk]||\"#888\";\n" +
        "      h+=`<rect x=\"${x}\" y=\"${y}\" width=\"${BW}\" height=\"${BH}\" rx=\"8\" fill=\"${col}\" opacity=\"0.93\" stroke=\"rgba(255,255,255,.12)\" stroke-width=\"1\"/>`;\n" +
        "      h+=`<text x=\"${x+BW/2}\" y=\"${y+BH/2}\" text-anchor=\"middle\" dominant-baseline=\"central\" font-size=\"17\" font-weight=\"800\" fill=\"white\" font-family=\"monospace\">${blk}</text>`;\n" +
        "    });\n" +
        "  });\n" +
        "  const heldEntries=Object.entries(s.held);\n" +
        "  const armPositions={Robot1:20,Robot2:428};\n" +
        "  heldEntries.forEach(([robot,blk])=>{\n" +
        "    const ax=armPositions[robot]||20;\n" +
        "    const isR1=robot===\"Robot1\";\n" +
        "    const color=isR1?\"#3b82f6\":\"#a855f7\";\n" +
        "    const lbl=isR1?\"R1\":\"R2\";\n" +
        "    const armY=18;\n" +
        "    h+=`<line x1=\"${ax+BW/2}\" y1=\"${armY-10}\" x2=\"${ax+BW/2}\" y2=\"${armY+BH+5}\" stroke=\"${color}\" stroke-width=\"3\" stroke-linecap=\"round\"/>`;\n" +
        "    h+=`<rect x=\"${ax}\" y=\"${armY}\" width=\"${BW}\" height=\"${BH}\" rx=\"8\" fill=\"${BLOC_COLORS[blk]||'#888'}\" opacity=\"0.93\" stroke=\"rgba(255,255,255,.12)\" stroke-width=\"1\"/>`;\n" +
        "    h+=`<text x=\"${ax+BW/2}\" y=\"${armY+BH/2}\" text-anchor=\"middle\" dominant-baseline=\"central\" font-size=\"17\" font-weight=\"800\" fill=\"white\" font-family=\"monospace\">${blk}</text>`;\n" +
        "    h+=`<text x=\"${ax+BW/2}\" y=\"${armY-18}\" text-anchor=\"middle\" font-size=\"11\" fill=\"${color}\" font-family=\"monospace\">${lbl}</text>`;\n" +
        "  });\n" +
        "  svg.innerHTML=h;\n" +
        "}\n" +
        "function renderAction(s){\n" +
        "  const el=document.getElementById(\"action-content\");\n" +
        "  if(!s.actionName){el.innerHTML=`<div style=\"font-size:13px;color:#64748b;line-height:1.7;margin-top:8px\">${s.desc}</div>`;return;}\n" +
        "  const bc=s.badge===\"coop\"?\"badge-coop\":s.badge===\"r1\"?\"badge-r1\":\"badge-r2\";\n" +
        "  const ag=s.badge===\"coop\"?\"Robot1 + Robot2 (coopération)\":s.agent;\n" +
        "  let h=`<div class=\"agent-badge ${bc}\">${ag}</div>`;\n" +
        "  h+=`<div class=\"action-name\">${s.actionName}</div>`;\n" +
        "  h+=`<div class=\"action-desc\">${s.desc}</div>`;\n" +
        "  if(s.preconditions.length){h+='<div class=\"strips-section\"><div class=\"strips-label\">Préconditions</div>';s.preconditions.forEach(p=>h+=`<div class=\"strips-item item-prec\">✓ ${p}</div>`);h+='</div>';}\n" +
        "  if(s.adds.length){h+='<div class=\"strips-section\"><div class=\"strips-label\">Ajouts</div>';s.adds.forEach(a=>h+=`<div class=\"strips-item item-add\">+ ${a}</div>`);h+='</div>';}\n" +
        "  if(s.dels.length){h+='<div class=\"strips-section\"><div class=\"strips-label\">Suppressions</div>';s.dels.forEach(d=>h+=`<div class=\"strips-item item-del\">- ${d}</div>`);h+='</div>';}\n" +
        "  el.innerHTML=h;\n" +
        "}\n" +
        "function renderDots(){\n" +
        "  const c=document.getElementById(\"dots\");\n" +
        "  c.innerHTML=steps.map((_,i)=>`<button class=\"step-dot${i===cur?' active':''}\" onclick=\"goTo(${i})\" title=\"Étape ${i}\"></button>`).join(\"\");\n" +
        "}\n" +
        "function render(){\n" +
        "  const s=steps[cur];\n" +
        "  renderSVG(s);renderAction(s);renderDots();\n" +
        "  document.getElementById(\"step-title\").textContent=s.label;\n" +
        "  document.getElementById(\"step-counter\").textContent=`Étape ${cur} / ${steps.length-1}`;\n" +
        "  document.getElementById(\"prev-btn\").disabled=(cur===0);\n" +
        "  document.getElementById(\"next-btn\").disabled=(cur===steps.length-1);\n" +
        "}\n" +
        "function go(dir){cur=Math.max(0,Math.min(steps.length-1,cur+dir));render();}\n" +
        "function goTo(i){cur=i;render();}\n" +
        "document.addEventListener(\"keydown\",e=>{\n" +
        "  if(e.key===\"ArrowRight\"||e.key===\"ArrowDown\")go(1);\n" +
        "  if(e.key===\"ArrowLeft\"||e.key===\"ArrowUp\")go(-1);\n" +
        "});\n" +
        "render();\n" +
        "</script>\n</body>\n</html>";
    }
}
