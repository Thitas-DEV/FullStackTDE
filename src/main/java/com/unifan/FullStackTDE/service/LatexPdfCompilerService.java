package com.unifan.FullStackTDE.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unifan.FullStackTDE.dto.ExamTemplateCompileRequestDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LatexPdfCompilerService {

    private static final Logger log = LoggerFactory.getLogger(LatexPdfCompilerService.class);
    private static final DateTimeFormatter BR_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public record CompiledPdfResult(byte[] pdfBytes, String compilerUsed, String resolvedLatex) {}

    public CompiledPdfResult compilePreview(ExamTemplateCompileRequestDTO request) {
        String resolvedLatex = resolvePlaceholders(request);

        Optional<byte[]> nativePdf = tryNativeLatexCompile(resolvedLatex);
        if (nativePdf.isPresent()) {
            return new CompiledPdfResult(nativePdf.get(), "pdflatex", resolvedLatex);
        }

        byte[] fallbackPdf = renderBuiltinPdf(request, resolvedLatex);
        return new CompiledPdfResult(fallbackPdf, "builtin-latex-pdf", resolvedLatex);
    }

    public String resolvePlaceholders(ExamTemplateCompileRequestDTO req) {
        String source = req.getLatexSource() != null ? req.getLatexSource() : "";
        String institution = notBlank(req.getInstitutionName(), "Centro Universitário Nobre — UNIFAN");
        String course = notBlank(req.getCourseName(), "Engenharia de Software");
        String code = notBlank(req.getCode(), "MODELO-UNIFAN");
        String name = notBlank(req.getName(), "Modelo Institucional de Avaliação");
        String instructions = notBlank(
                req.getHeaderInstructions(),
                "Leia atentamente todas as questões. Utilize caneta azul ou preta. Não é permitido o uso de dispositivos eletrônicos."
        );
        String today = LocalDate.now().format(BR_DATE);
        String sampleQuestions = buildSampleQuestionsLatex(req.getEnabledQuestionPresets());
        String answerSheet = req.isIncludeAnswerSheet() ? buildSampleAnswerSheetLatex() : "";
        String rubric = req.isIncludeGradingRubric() ? buildSampleRubricLatex() : "";

        Map<String, String> replacements = new LinkedHashMap<>();
        replacements.put("{{INSTITUICAO}}", institution);
        replacements.put("{{CURSO}}", course);
        replacements.put("{{DISCIPLINA}}", "Arquitetura e Engenharia de Software");
        replacements.put("{{PROFESSOR}}", "Prof. Dr. Docente Exemplo");
        replacements.put("{{TURMA}}", "TURMA A — 2026.2");
        replacements.put("{{TURNO}}", "Noturno");
        replacements.put("{{SEMESTRE}}", "2026/2");
        replacements.put("{{TIPO_PROVA}}", "AV1 — Avaliação Oficial");
        replacements.put("{{DATA}}", today);
        replacements.put("{{VALOR_MAXIMO}}", "10,0 pontos");
        replacements.put("{{CODIGO_MODELO}}", code);
        replacements.put("{{NOME_MODELO}}", name);
        replacements.put("{{INSTRUCOES}}", instructions);
        replacements.put("{{QUESTOES}}", sampleQuestions);
        replacements.put("{{FOLHA_RESPOSTA}}", answerSheet);
        replacements.put("{{GABARITO}}", rubric);

        String result = source;
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private Optional<byte[]> tryNativeLatexCompile(String latexSource) {
        String compiler = detectNativeCompiler();
        if (compiler == null) {
            return Optional.empty();
        }

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("academiabank-latex-");
            Path texFile = tempDir.resolve("modelo.tex");
            Files.writeString(texFile, latexSource, StandardCharsets.UTF_8);

            List<String> command = compiler.equals("tectonic")
                    ? List.of("tectonic", "--outdir", tempDir.toString(), texFile.toString())
                    : List.of(compiler, "-no-shell-escape", "-interaction=nonstopmode", "-halt-on-error",
                              "-output-directory=" + tempDir, texFile.toString());

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(tempDir.toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("Native LaTeX compiler timed out, falling back to built-in PDF renderer.");
                return Optional.empty();
            }

            Path pdfFile = tempDir.resolve("modelo.pdf");
            if (process.exitValue() == 0 && Files.exists(pdfFile)) {
                return Optional.of(Files.readAllBytes(pdfFile));
            }
            log.warn("Native LaTeX compiler exited with code {}, falling back to built-in PDF renderer.", process.exitValue());
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Native LaTeX compilation unavailable ({}), falling back to built-in PDF renderer.", ex.getMessage());
            return Optional.empty();
        } finally {
            if (tempDir != null) {
                try (var walk = Files.walk(tempDir)) {
                    walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
                } catch (IOException ignored) {
                }
            }
        }
    }

    private String detectNativeCompiler() {
        for (String candidate : List.of("pdflatex", "xelatex", "tectonic")) {
            try {
                Process p = new ProcessBuilder("which", candidate).start();
                if (p.waitFor(2, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    return candidate;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String buildSampleQuestionsLatex(List<String> enabledPresets) {
        List<String> presets = (enabledPresets == null || enabledPresets.isEmpty())
                ? List.of("MULTI_CHOICE_5", "PARAGRAPH_LINED", "ASSERTION_REASON")
                : enabledPresets;

        StringBuilder sb = new StringBuilder();
        int qNum = 1;
        for (String preset : presets.stream().limit(4).toList()) {
            switch (preset) {
                case "MULTI_CHOICE_4" -> sb.append("""
                        \\section*{Questão %d — Múltipla Escolha (4 alternativas) [2,0 pts]}
                        Em sistemas distribuídos modernos, qual princípio garante que serviços independentes possam evoluir e escalar sem acoplamento de banco de dados?
                        \\begin{enumerate}
                          \\item (A) Banco de dados monolítico compartilhado.
                          \\item (B) Isolamento de persistência por microsserviço (Database per Service).
                          \\item (C) Acoplamento síncrono obrigatório em memória.
                          \\item (D) Eliminação de contratos de API.
                        \\end{enumerate}

                        """.formatted(qNum++));
                case "PARAGRAPH_LINED" -> sb.append("""
                        \\section*{Questão %d — Discursiva com Linhas Pautadas [3,0 pts]}
                        Explique a diferença entre coesão e acoplamento na arquitetura de software e apresente dois exemplos práticos de como aumentar a coesão em um módulo de domínio.
                        \\linhasresposta{5}

                        """.formatted(qNum++));
                case "AFFIRMATIVE_VF" -> sb.append("""
                        \\section*{Questão %d — Verdadeiro ou Falso (V/F) [2,0 pts]}
                        Assinale (V) para Verdadeiro e (F) para Falso nas afirmações abaixo:
                        \\begin{itemize}
                          \\item (   ) O princípio da responsabilidade única (SRP) reduz impactos colaterais em manutenções.
                          \\item (   ) Testes unitários substituem integralmente testes de integração e contrato.
                          \\item (   ) Índices B-Tree aceleram buscas ordenadas e consultas por intervalo em bancos relacionais.
                        \\end{itemize}

                        """.formatted(qNum++));
                case "ASSERTION_REASON" -> sb.append("""
                        \\section*{Questão %d — Asserção e Razão (Padrão ENADE) [2,5 pts]}
                        Avalie as asserções a seguir e a relação proposta entre elas:
                        \\textbf{I.} A normalização até a 3ª Forma Normal reduz redundâncias e anomalias de atualização.
                        \\textbf{PORQUE}
                        \\textbf{II.} Ela elimina dependências transitivas de atributos não-chave em relação à chave primária.
                        \\begin{enumerate}
                          \\item (A) As asserções I e II são proposições verdadeiras, e a II é uma justificativa correta da I.
                          \\item (B) As asserções I e II são proposições verdadeiras, mas a II não é uma justificativa correta da I.
                          \\item (C) A asserção I é uma proposição verdadeira, e a II é uma proposição falsa.
                          \\item (D) A asserção I é uma proposição falsa, e a II é uma proposição verdadeira.
                          \\item (E) As asserções I e II são proposições falsas.
                        \\end{enumerate}

                        """.formatted(qNum++));
                case "MULTIPLE_ANSWER_ROMAN" -> sb.append("""
                        \\section*{Questão %d — Múltipla Resposta (Itens Romanos) [2,0 pts]}
                        Analise as afirmativas a seguir sobre engenharia de requisitos:
                        \\begin{itemize}
                          \\item I. Requisitos não funcionais definem restrições de desempenho, segurança e disponibilidade.
                          \\item II. Prototipação iterativa auxilia na validação precoce junto aos stakeholders.
                          \\item III. Requisitos funcionais nunca sofrem alterações após a fase inicial.
                        \\end{itemize}
                        É correto o que se afirma em: (A) I, apenas. (B) I e II, apenas. (C) II e III, apenas. (D) I, II e III.

                        """.formatted(qNum++));
                case "NUMERICAL_CALC" -> sb.append("""
                        \\section*{Questão %d — Numérica / Cálculo Exato [2,5 pts]}
                        Calcule a vazão média de um sistema que processa $N = 4.800$ requisições em $\\Delta t = 120$ segundos. Apresente o desenvolvimento e registre o resultado final com unidade (req/s).
                        \\begin{equation}
                          \\lambda = \\frac{N}{\\Delta t}
                        \\end{equation}
                        Resposta Final: [ __________________ req/s ]

                        """.formatted(qNum++));
                case "CODE_BLOCK" -> sb.append("""
                        \\section*{Questão %d — Análise de Código-Fonte [2,0 pts]}
                        Analise a função abaixo e determine sua complexidade assintótica no pior caso:
                        \\begin{lstlisting}
                        int buscaBinaria(int[] v, int alvo) {
                            int ini = 0, fim = v.length - 1;
                            while (ini <= fim) {
                                int meio = (ini + fim) >>> 1;
                                if (v[meio] == alvo) return meio;
                                if (v[meio] < alvo) ini = meio + 1; else fim = meio - 1;
                            }
                            return -1;
                        }
                        \\end{lstlisting}
                        Resposta: (A) O(1)  (B) O(log n)  (C) O(n)  (D) O(n log n)

                        """.formatted(qNum++));
                default -> sb.append("""
                        \\section*{Questão %d — Múltipla Escolha (5 alternativas) [2,0 pts]}
                        Considerando as boas práticas de desenvolvimento de sistemas web seguros, qual mecanismo protege diretamente contra injeção de SQL (SQL Injection)?
                        \\begin{enumerate}
                          \\item (A) Concatenação direta de strings em consultas dinâmicas.
                          \\item (B) Uso de consultas parametrizadas (Prepared Statements / JPA Criteria).
                          \\item (C) Armazenamento de senhas em texto puro no banco.
                          \\item (D) Desabilitação de controle de acesso por papéis.
                          \\item (E) Exposição de stack traces completos ao usuário final.
                        \\end{enumerate}

                        """.formatted(qNum++));
            }
        }
        return sb.toString();
    }

    private String buildSampleAnswerSheetLatex() {
        return """
                \\section*{Cartão-Resposta / Folha de Gabarito}
                Preencha completamente o círculo correspondente à alternativa escolhida com caneta azul ou preta.
                """;
    }

    private String buildSampleRubricLatex() {
        return """
                \\section*{Gabarito Comentado e Rubrica de Correção (Uso Docente)}
                Critérios de correção: domínio conceitual (50%), clareza argumentativa (30%) e aplicação técnica (20%).
                """;
    }

    // =========================================================================
    // Pure-Java PDF 1.4 Renderer (LaTeX-aware fallback when pdflatex is absent)
    // =========================================================================

    private byte[] renderBuiltinPdf(ExamTemplateCompileRequestDTO req, String resolvedLatex) {
        JsonNode layout = parseLayoutJson(req.getLayoutConfig());
        boolean isLetter = "LETTER".equalsIgnoreCase(req.getPaperSize());
        float pageW = isLetter ? 612f : 595.28f;
        float pageH = isLetter ? 792f : 841.89f;

        if (layout != null && "landscape".equalsIgnoreCase(textAt(layout, "page", "orientation"))) {
            float tmp = pageW;
            pageW = pageH;
            pageH = tmp;
        }

        int columns = (req.getColumnsCount() != null && req.getColumnsCount() == 2) ? 2 : 1;
        float baseFontSize = req.getFontSizePt() != null
                ? Math.max(9f, Math.min(15f, req.getFontSizePt()))
                : 11f;

        String institution = notBlank(req.getInstitutionName(), "Centro Universitário Nobre — UNIFAN");
        String code = notBlank(req.getCode(), "MODELO-UNIFAN");
        String name = notBlank(req.getName(), "Modelo de Prova Institucional");
        String course = notBlank(req.getCourseName(), "Engenharia de Software");
        String instructions = notBlank(req.getHeaderInstructions(), "");

        boolean hasBuilderHeader = layout != null
                && boolAt(layout, false, "header", "enabled")
                && !"latex".equalsIgnoreCase(textAt(layout, "header", "mode"));

        String bodyLatex = resolvedLatex;
        if (hasBuilderHeader) {
            bodyLatex = bodyLatex.replaceAll("(?s)% === BEGIN_HEADER ===.*?% === END_HEADER ===", "");
        }

        List<DocBlock> blocks = parseLatexToBlocks(bodyLatex);

        Map<String, String> vars = buildVariablesMap(req);
        SimplePdfBuilder pdf = new SimplePdfBuilder(pageW, pageH, columns, baseFontSize, layout, vars);

        if (hasBuilderHeader) {
            pdf.drawDynamicHeader(layout.path("header"), instructions, vars);
        }

        for (DocBlock block : blocks) {
            switch (block.type) {
                case SECTION -> pdf.drawSectionHeading(block.text);
                case SUBSECTION -> pdf.drawSubHeading(block.text);
                case PARAGRAPH -> pdf.drawParagraph(block.text, false);
                case BOLD_LINE -> pdf.drawParagraph(block.text, true);
                case LIST_ITEM -> pdf.drawListItem(block.text);
                case CODE -> pdf.drawCodeBlock(block.text);
                case EQUATION -> pdf.drawEquationBlock(block.text);
                case RULED_LINES -> pdf.drawRuledLines(block.count);
                case HORIZONTAL_RULE -> pdf.drawDivider();
                case PAGE_BREAK -> pdf.newPage();
            }
        }

        if (req.isIncludeAnswerSheet()) {
            pdf.drawAnswerSheetGrid();
        }

        return pdf.build();
    }

    private JsonNode parseLayoutJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readTree(raw);
        } catch (Exception ex) {
            log.warn("Invalid layoutConfig JSON ignored: {}", ex.getMessage());
            return null;
        }
    }

    private Map<String, String> buildVariablesMap(ExamTemplateCompileRequestDTO req) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("{{INSTITUICAO}}", notBlank(req.getInstitutionName(), "Centro Universitário Nobre — UNIFAN"));
        map.put("{{CURSO}}", notBlank(req.getCourseName(), "Engenharia de Software"));
        map.put("{{DISCIPLINA}}", "Arquitetura e Engenharia de Software");
        map.put("{{PROFESSOR}}", "Prof. Dr. Docente Exemplo");
        map.put("{{TURMA}}", "TURMA A — 2026.2");
        map.put("{{TURNO}}", "Noturno");
        map.put("{{SEMESTRE}}", "2026/2");
        map.put("{{TIPO_PROVA}}", "AV1 — Avaliação Oficial");
        map.put("{{DATA}}", LocalDate.now().format(BR_DATE));
        map.put("{{VALOR_MAXIMO}}", "10,0 pontos");
        map.put("{{CODIGO_MODELO}}", notBlank(req.getCode(), "MODELO-UNIFAN"));
        map.put("{{NOME_MODELO}}", notBlank(req.getName(), "Modelo Institucional de Avaliação"));
        map.put("{{INSTRUCOES}}", notBlank(req.getHeaderInstructions(), ""));
        return map;
    }

    private static String textAt(JsonNode root, String... path) {
        JsonNode cur = root;
        for (String p : path) {
            if (cur == null || cur.isMissingNode()) return "";
            cur = cur.path(p);
        }
        return cur != null && cur.isValueNode() ? cur.asText("") : "";
    }

    private static boolean boolAt(JsonNode root, boolean fallback, String... path) {
        JsonNode cur = root;
        for (String p : path) {
            if (cur == null || cur.isMissingNode()) return fallback;
            cur = cur.path(p);
        }
        return cur != null && cur.isBoolean() ? cur.asBoolean() : fallback;
    }

    private static float floatAt(JsonNode root, float fallback, String... path) {
        JsonNode cur = root;
        for (String p : path) {
            if (cur == null || cur.isMissingNode()) return fallback;
            cur = cur.path(p);
        }
        return cur != null && cur.isNumber() ? (float) cur.asDouble() : fallback;
    }

    private static String interpolate(String template, Map<String, String> vars) {
        if (template == null || template.isEmpty()) return "";
        String res = template;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            res = res.replace(e.getKey(), e.getValue());
        }
        return res;
    }

    private static float[] parseHexRgb(String hex, float dr, float dg, float db) {
        if (hex == null || hex.isBlank()) return new float[]{dr, dg, db};
        String c = hex.replace("#", "").trim();
        if (c.length() == 3) {
            c = "" + c.charAt(0) + c.charAt(0) + c.charAt(1) + c.charAt(1) + c.charAt(2) + c.charAt(2);
        }
        if (c.length() != 6) return new float[]{dr, dg, db};
        try {
            int r = Integer.parseInt(c.substring(0, 2), 16);
            int g = Integer.parseInt(c.substring(2, 4), 16);
            int b = Integer.parseInt(c.substring(4, 6), 16);
            return new float[]{r / 255f, g / 255f, b / 255f};
        } catch (NumberFormatException ex) {
            return new float[]{dr, dg, db};
        }
    }

    private enum BlockType {
        SECTION, SUBSECTION, PARAGRAPH, BOLD_LINE, LIST_ITEM, CODE, EQUATION, RULED_LINES, HORIZONTAL_RULE, PAGE_BREAK
    }

    private record DocBlock(BlockType type, String text, int count) {}

    private List<DocBlock> parseLatexToBlocks(String latex) {
        String body = latex;
        int beginIdx = body.indexOf("\\begin{document}");
        if (beginIdx >= 0) {
            body = body.substring(beginIdx + "\\begin{document}".length());
        }
        int endIdx = body.indexOf("\\end{document}");
        if (endIdx >= 0) {
            body = body.substring(0, endIdx);
        }

        // Remove LaTeX comments (not escaped \%)
        String[] rawLines = body.replace("\r\n", "\n").split("\n");
        List<DocBlock> blocks = new ArrayList<>();
        boolean inCode = false;
        boolean inEquation = false;
        StringBuilder buffer = new StringBuilder();
        int enumCounter = 0;
        boolean inEnum = false;

        Pattern sectionPat = Pattern.compile("\\\\section\\*?\\{(.+)\\}");
        Pattern subSectionPat = Pattern.compile("\\\\subsection\\*?\\{(.+)\\}");
        Pattern linesPat = Pattern.compile("\\\\linhasresposta\\{(\\d+)\\}");
        Pattern questaoPat = Pattern.compile("\\\\questao\\{(.+)\\}");

        for (String raw : rawLines) {
            String line = stripLatexComment(raw).trim();

            if (line.contains("\\begin{lstlisting}") || line.contains("\\begin{verbatim}")) {
                inCode = true;
                buffer.setLength(0);
                continue;
            }
            if (inCode) {
                if (line.contains("\\end{lstlisting}") || line.contains("\\end{verbatim}")) {
                    inCode = false;
                    blocks.add(new DocBlock(BlockType.CODE, buffer.toString(), 0));
                    buffer.setLength(0);
                } else {
                    if (!buffer.isEmpty()) buffer.append("\n");
                    buffer.append(raw.replace("\t", "    "));
                }
                continue;
            }

            if (line.contains("\\begin{equation") || line.contains("\\begin{align")) {
                inEquation = true;
                buffer.setLength(0);
                continue;
            }
            if (inEquation) {
                if (line.contains("\\end{equation") || line.contains("\\end{align")) {
                    inEquation = false;
                    blocks.add(new DocBlock(BlockType.EQUATION, cleanLatexInline(buffer.toString()), 0));
                    buffer.setLength(0);
                } else {
                    if (!buffer.isEmpty()) buffer.append("  ");
                    buffer.append(line);
                }
                continue;
            }

            if (line.isEmpty()) continue;
            if (line.startsWith("\\usepackage") || line.startsWith("\\documentclass")
                    || line.startsWith("\\geometry") || line.startsWith("\\pagestyle")
                    || line.startsWith("\\fancy") || line.startsWith("\\renewcommand")
                    || line.startsWith("\\newcommand") || line.startsWith("\\setlength")
                    || line.startsWith("\\maketitle") || line.startsWith("\\vspace")
                    || line.startsWith("\\noindent") && line.equals("\\noindent")) {
                continue;
            }

            if (line.contains("\\newpage") || line.contains("\\clearpage")) {
                blocks.add(new DocBlock(BlockType.PAGE_BREAK, "", 0));
                continue;
            }

            if (line.equals("\\hrule") || line.startsWith("\\rule{")) {
                blocks.add(new DocBlock(BlockType.HORIZONTAL_RULE, "", 0));
                continue;
            }

            Matcher linesMatcher = linesPat.matcher(line);
            if (linesMatcher.find()) {
                int count = Math.max(1, Math.min(20, Integer.parseInt(linesMatcher.group(1))));
                blocks.add(new DocBlock(BlockType.RULED_LINES, "", count));
                continue;
            }

            Matcher secMatcher = sectionPat.matcher(line);
            if (secMatcher.find()) {
                blocks.add(new DocBlock(BlockType.SECTION, cleanLatexInline(secMatcher.group(1)), 0));
                continue;
            }

            Matcher subMatcher = subSectionPat.matcher(line);
            if (subMatcher.find()) {
                blocks.add(new DocBlock(BlockType.SUBSECTION, cleanLatexInline(subMatcher.group(1)), 0));
                continue;
            }

            Matcher qMatcher = questaoPat.matcher(line);
            if (qMatcher.find()) {
                blocks.add(new DocBlock(BlockType.SECTION, cleanLatexInline(qMatcher.group(1)), 0));
                continue;
            }

            if (line.contains("\\begin{enumerate}")) {
                inEnum = true;
                enumCounter = 0;
                continue;
            }
            if (line.contains("\\end{enumerate}")) {
                inEnum = false;
                continue;
            }
            if (line.contains("\\begin{itemize}") || line.contains("\\end{itemize}")
                    || line.contains("\\begin{center}") || line.contains("\\end{center}")
                    || line.contains("\\begin{tabular") || line.contains("\\end{tabular")
                    || line.contains("\\begin{figure") || line.contains("\\end{figure")
                    || line.contains("\\begin{tcolorbox") || line.contains("\\end{tcolorbox")
                    || line.contains("\\begin{multicols") || line.contains("\\end{multicols")
                    || line.equals("\\hline") || line.equals("\\toprule") || line.equals("\\midrule") || line.equals("\\bottomrule")) {
                continue;
            }

            if (line.startsWith("\\item")) {
                String content = cleanLatexInline(line.replaceFirst("^\\\\item(\\[[^\\]]*\\])?\\s*", ""));
                if (inEnum) {
                    enumCounter++;
                    String prefix = content.matches("^\\([A-Ea-e]\\).*") ? "" : enumCounter + ") ";
                    blocks.add(new DocBlock(BlockType.LIST_ITEM, prefix + content, 0));
                } else {
                    blocks.add(new DocBlock(BlockType.LIST_ITEM, "• " + content, 0));
                }
                continue;
            }

            // Table rows with &
            if (line.contains(" & ") && line.contains("\\\\")) {
                String row = cleanLatexInline(line.replace("\\\\", "").replace(" & ", "   |   "));
                if (!row.isBlank()) {
                    blocks.add(new DocBlock(BlockType.LIST_ITEM, row, 0));
                }
                continue;
            }

            String cleaned = cleanLatexInline(line);
            if (!cleaned.isBlank()) {
                boolean isBold = line.startsWith("\\textbf{") && line.endsWith("}");
                blocks.add(new DocBlock(isBold ? BlockType.BOLD_LINE : BlockType.PARAGRAPH, cleaned, 0));
            }
        }

        return blocks;
    }

    private String stripLatexComment(String line) {
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '%' && (i == 0 || line.charAt(i - 1) != '\\')) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private String cleanLatexInline(String text) {
        String s = text;
        s = s.replace("\\\\%", "%").replace("\\%", "%").replace("\\&", "&").replace("\\_", "_");
        s = s.replace("\\\\", " ");
        s = s.replace("\\Delta", "Δ").replace("\\lambda", "λ").replace("\\alpha", "α")
                .replace("\\beta", "β").replace("\\pi", "π").replace("\\leq", "<=")
                .replace("\\geq", ">=").replace("\\neq", "!=").replace("\\times", "x")
                .replace("\\pm", "+/-").replace("\\cdot", "·").replace("\\infty", "inf");
        s = s.replaceAll("\\\\frac\\{([^}]*)\\}\\{([^}]*)\\}", "($1) / ($2)");
        s = s.replaceAll("\\\\sqrt\\{([^}]*)\\}", "sqrt($1)");
        s = s.replaceAll("\\\\textbf\\{([^}]*)\\}", "$1");
        s = s.replaceAll("\\\\textit\\{([^}]*)\\}", "$1");
        s = s.replaceAll("\\\\emph\\{([^}]*)\\}", "$1");
        s = s.replaceAll("\\\\underline\\{([^}]*)\\}", "$1");
        s = s.replaceAll("\\\\texttt\\{([^}]*)\\}", "$1");
        s = s.replaceAll("\\\\caption\\{([^}]*)\\}", "Figura: $1");
        s = s.replaceAll("\\\\includegraphics(\\[[^\\]]*\\])?\\{([^}]*)\\}", "[ Espaço reservado para imagem: $2 ]");
        s = s.replaceAll("\\\\[a-zA-Z]+\\*?(\\[[^\\]]*\\])?", "");
        s = s.replace("{", "").replace("}", "").replace("$", "");
        return s.replaceAll("\\s+", " ").trim();
    }

    private static String notBlank(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    // =========================================================================
    // Minimal Spec-Compliant PDF 1.4 Writer (Helvetica + Courier, WinAnsi)
    // =========================================================================

    private static final class SimplePdfBuilder {
        private static final float MM_TO_PT = 2.83465f;
        private final float pageW;
        private final float pageH;
        private final int columns;
        private final float baseFont;
        private final float marginTop;
        private final float marginRight;
        private final float marginBottom;
        private final float marginLeft;
        private final float footerHeight;
        private final float colGap;
        private final JsonNode layout;
        private final Map<String, String> vars;
        private final float[] questionAccentRgb;

        private final List<StringBuilder> pages = new ArrayList<>();
        private StringBuilder current;
        private int currentCol = 0;
        private float colTopY;
        private float y;

        SimplePdfBuilder(float pageW, float pageH, int columns, float baseFont, JsonNode layout, Map<String, String> vars) {
            this.pageW = pageW;
            this.pageH = pageH;
            this.columns = columns;
            this.baseFont = baseFont;
            this.layout = layout;
            this.vars = vars;
            this.marginTop = floatAt(layout, 18f, "page", "marginTopMm") * MM_TO_PT;
            this.marginRight = floatAt(layout, 18f, "page", "marginRightMm") * MM_TO_PT;
            this.marginBottom = floatAt(layout, 18f, "page", "marginBottomMm") * MM_TO_PT;
            this.marginLeft = floatAt(layout, 18f, "page", "marginLeftMm") * MM_TO_PT;
            this.footerHeight = (layout != null && boolAt(layout, false, "footer", "enabled")) ? 26f : 8f;
            this.colGap = floatAt(layout, 8f, "page", "columnGapMm") * MM_TO_PT;
            this.questionAccentRgb = parseHexRgb(textAt(layout, "questions", "accentColor"), 0.0f, 0.25f, 0.55f);
            startNewPage();
        }

        private float usableWidth() {
            return pageW - marginLeft - marginRight;
        }

        private float colWidth() {
            float usable = usableWidth();
            return columns == 2 ? (usable - colGap) / 2f : usable;
        }

        private float colLeftX() {
            return marginLeft + currentCol * (colWidth() + colGap);
        }

        private void startNewPage() {
            current = new StringBuilder();
            pages.add(current);
            currentCol = 0;
            colTopY = pageH - marginTop;
            y = colTopY;
            drawPageBorderIfConfigured();
        }

        private void drawPageBorderIfConfigured() {
            if (layout == null) return;
            String style = textAt(layout, "page", "border", "style");
            if (style.isEmpty() || "none".equalsIgnoreCase(style)) return;

            float inset = floatAt(layout, 8f, "page", "border", "insetMm") * MM_TO_PT;
            float width = floatAt(layout, 1f, "page", "border", "widthPt");
            float[] rgb = parseHexRgb(textAt(layout, "page", "border", "color"), 0.0f, 0.32f, 0.68f);

            if ("accent-top".equalsIgnoreCase(style)) {
                current.append(String.format(Locale.US,
                        "%.3f %.3f %.3f rg 0 %.2f %.2f %.2f re f 0 0 0 rg\n",
                        rgb[0], rgb[1], rgb[2], pageH - inset, pageW, inset));
                return;
            }

            float bx = inset;
            float by = inset;
            float bw = pageW - 2 * inset;
            float bh = pageH - 2 * inset;

            current.append("q ");
            if ("dashed".equalsIgnoreCase(style)) {
                current.append("[6 4] 0 d ");
            } else if ("dotted".equalsIgnoreCase(style)) {
                current.append("[1.5 3] 0 d ");
            }
            current.append(String.format(Locale.US,
                    "%.3f %.3f %.3f RG %.2f w %.2f %.2f %.2f %.2f re S ",
                    rgb[0], rgb[1], rgb[2], width, bx, by, bw, bh));
            if ("double".equalsIgnoreCase(style)) {
                float off = width + 2.5f;
                current.append(String.format(Locale.US,
                        "%.2f %.2f %.2f %.2f re S ",
                        bx + off, by + off, bw - 2 * off, bh - 2 * off));
            }
            current.append("Q\n");
        }

        void newPage() {
            startNewPage();
        }

        private void ensureSpace(float needed) {
            if (y - needed < marginBottom + footerHeight) {
                if (columns == 2 && currentCol == 0) {
                    currentCol = 1;
                    y = colTopY;
                    if (layout == null || boolAt(layout, true, "page", "columnRule")) {
                        float midX = marginLeft + colWidth() + colGap / 2f;
                        current.append(String.format(Locale.US,
                                "0.82 0.85 0.88 RG 0.5 w %.2f %.2f m %.2f %.2f l S 0 0 0 RG\n",
                                midX, colTopY, midX, marginBottom + footerHeight));
                    }
                } else {
                    startNewPage();
                }
            }
        }

        void drawDynamicHeader(JsonNode hdr, String instructions, Map<String, String> vars) {
            float fullW = usableWidth();
            String style = textAt(hdr, "style");
            String title = interpolate(textAt(hdr, "titleTemplate"), vars);
            String subtitle = interpolate(textAt(hdr, "subtitleTemplate"), vars);
            String meta = interpolate(textAt(hdr, "metaLineTemplate"), vars);
            boolean showBadge = boolAt(hdr, true, "showBadgeCode");
            String badge = showBadge ? interpolate(textAt(hdr, "badgeTemplate"), vars) : "";
            float[] accent = parseHexRgb(textAt(hdr, "accentColor"), 0.0f, 0.32f, 0.68f);
            float[] bg = parseHexRgb(textAt(hdr, "backgroundColor"), 0.96f, 0.97f, 1.0f);
            float[] textRgb = parseHexRgb(textAt(hdr, "textColor"), 0.08f, 0.10f, 0.14f);
            boolean filledBanner = "filled-banner".equalsIgnoreCase(style);

            JsonNode fieldsNode = hdr.path("studentFields");
            int fieldRows = fieldsNode.isArray() && !fieldsNode.isEmpty() ? (int) Math.ceil(fieldsNode.size() / 2.0) : 0;
            float boxH = 22f
                    + (!title.isBlank() ? 16f : 0f)
                    + (!subtitle.isBlank() ? 14f : 0f)
                    + (!meta.isBlank() ? 13f : 0f)
                    + (fieldRows > 0 ? fieldRows * 16f + 8f : 0f);
            float boxBottom = y - boxH;

            if ("boxed".equalsIgnoreCase(style) || "top-accent".equalsIgnoreCase(style) || filledBanner) {
                float[] fill = filledBanner ? accent : bg;
                current.append(String.format(Locale.US,
                        "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f\n",
                        fill[0], fill[1], fill[2], marginLeft, boxBottom, fullW, boxH));
                current.append(String.format(Locale.US,
                        "%.3f %.3f %.3f RG 1.0 w %.2f %.2f %.2f %.2f re S\n",
                        accent[0], accent[1], accent[2], marginLeft, boxBottom, fullW, boxH));
                if ("top-accent".equalsIgnoreCase(style)) {
                    current.append(String.format(Locale.US,
                            "%.3f %.3f %.3f rg %.2f %.2f %.2f 4 re f 0 0 0 rg\n",
                            accent[0], accent[1], accent[2], marginLeft, y - 4f, fullW));
                }
            } else if ("minimal-line".equalsIgnoreCase(style)) {
                current.append(String.format(Locale.US,
                        "%.3f %.3f %.3f RG 1.2 w %.2f %.2f m %.2f %.2f l S\n",
                        accent[0], accent[1], accent[2], marginLeft, boxBottom, pageW - marginRight, boxBottom));
            }

            float curY = y - 18f;
            float[] titleCol = filledBanner ? new float[]{1f, 1f, 1f} : accent;
            float[] bodyCol = filledBanner ? new float[]{1f, 1f, 1f} : textRgb;

            if (!title.isBlank()) {
                drawTextAt("F2", 11.5f, marginLeft + 10f, curY, title.toUpperCase(Locale.ROOT), titleCol[0], titleCol[1], titleCol[2]);
                if (!badge.isBlank()) {
                    drawTextAt("F1", 8.5f, pageW - marginRight - 110f, curY, badge, bodyCol[0], bodyCol[1], bodyCol[2]);
                }
                curY -= 16f;
            }
            if (!subtitle.isBlank()) {
                drawTextAt("F2", 10f, marginLeft + 10f, curY, subtitle, bodyCol[0], bodyCol[1], bodyCol[2]);
                curY -= 14f;
            }
            if (!meta.isBlank()) {
                drawTextAt("F1", 8.8f, marginLeft + 10f, curY, meta, bodyCol[0], bodyCol[1], bodyCol[2]);
                curY -= 13f;
            }

            if (fieldsNode.isArray() && !fieldsNode.isEmpty()) {
                curY -= 4f;
                StringBuilder rowBuf = new StringBuilder();
                int colIdx = 0;
                for (JsonNode f : fieldsNode) {
                    String label = f.path("label").asText("");
                    String placeholder = interpolate(f.path("placeholder").asText(""), vars);
                    String val = placeholder.isBlank() ? "________________________" : placeholder;
                    if (colIdx > 0) rowBuf.append("    ");
                    rowBuf.append(label).append(": ").append(val);
                    colIdx++;
                    if (colIdx == 2) {
                        drawTextAt("F1", 8.5f, marginLeft + 10f, curY, rowBuf.toString(), bodyCol[0], bodyCol[1], bodyCol[2]);
                        curY -= 15f;
                        rowBuf.setLength(0);
                        colIdx = 0;
                    }
                }
                if (!rowBuf.isEmpty()) {
                    drawTextAt("F1", 8.5f, marginLeft + 10f, curY, rowBuf.toString(), bodyCol[0], bodyCol[1], bodyCol[2]);
                }
            }

            y = boxBottom - 10f;

            if (boolAt(hdr, true, "showInstructions") && !instructions.isBlank()) {
                String instrTitle = textAt(hdr, "instructionsTitle");
                String prefix = instrTitle.isBlank() ? "" : instrTitle + " ";
                List<String> lines = wrapText(prefix + instructions, fullW - 16f, 8.5f);
                float instrH = lines.size() * 11.5f + 10f;
                current.append(String.format(Locale.US,
                        "0.97 0.98 0.99 rg %.2f %.2f %.2f %.2f re f 0.80 0.84 0.88 RG 0.5 w %.2f %.2f %.2f %.2f re S\n",
                        marginLeft, y - instrH, fullW, instrH, marginLeft, y - instrH, fullW, instrH));
                float iy = y - 13f;
                for (String l : lines) {
                    drawTextAt("F3", 8.5f, marginLeft + 8f, iy, l, 0.28f, 0.32f, 0.38f);
                    iy -= 11.5f;
                }
                y = y - instrH - 12f;
            }

            colTopY = y;
        }

        void drawSectionHeading(String text) {
            float lineH = baseFont + 5f;
            List<String> lines = wrapText(text, colWidth(), baseFont + 0.5f);
            ensureSpace(lines.size() * lineH + 14f);
            y -= 6f;
            for (String line : lines) {
                drawTextAt("F2", baseFont + 0.5f, colLeftX(), y, line,
                        questionAccentRgb[0], questionAccentRgb[1], questionAccentRgb[2]);
                y -= lineH;
            }
            current.append(String.format(Locale.US,
                    "%.3f %.3f %.3f RG 0.6 w %.2f %.2f m %.2f %.2f l S\n",
                    questionAccentRgb[0], questionAccentRgb[1], questionAccentRgb[2],
                    colLeftX(), y + 4f, colLeftX() + colWidth(), y + 4f));
            y -= 5f;
        }

        void drawSubHeading(String text) {
            float lineH = baseFont + 4f;
            List<String> lines = wrapText(text, colWidth(), baseFont);
            ensureSpace(lines.size() * lineH + 8f);
            for (String line : lines) {
                drawTextAt("F2", baseFont, colLeftX(), y, line, 0.12f, 0.16f, 0.22f);
                y -= lineH;
            }
            y -= 3f;
        }

        void drawParagraph(String text, boolean bold) {
            float lineH = baseFont + 3.8f;
            List<String> lines = wrapText(text, colWidth(), baseFont);
            ensureSpace(lineH * 2f);
            for (String line : lines) {
                ensureSpace(lineH);
                drawTextAt(bold ? "F2" : "F1", baseFont, colLeftX(), y, line, 0.10f, 0.12f, 0.15f);
                y -= lineH;
            }
            y -= 4f;
        }

        void drawListItem(String text) {
            float lineH = baseFont + 3.5f;
            float indent = 12f;
            List<String> lines = wrapText(text, colWidth() - indent, baseFont - 0.3f);
            for (String line : lines) {
                ensureSpace(lineH);
                drawTextAt("F1", baseFont - 0.3f, colLeftX() + indent, y, line, 0.12f, 0.14f, 0.18f);
                y -= lineH;
            }
            y -= 2f;
        }

        void drawCodeBlock(String codeText) {
            String[] lines = codeText.split("\n");
            float fontSize = Math.max(7.5f, baseFont - 2f);
            float lineH = fontSize + 3f;
            float boxH = lines.length * lineH + 10f;
            ensureSpace(Math.min(boxH, 120f));
            current.append(String.format(Locale.US,
                    "0.95 0.96 0.98 rg %.2f %.2f %.2f %.2f re f 0.80 0.83 0.88 RG 0.5 w %.2f %.2f %.2f %.2f re S\n",
                    colLeftX(), y - boxH + 6f, colWidth(), boxH, colLeftX(), y - boxH + 6f, colWidth(), boxH));
            float cy = y - 4f;
            for (String line : lines) {
                String trimmed = line.length() > 82 ? line.substring(0, 82) : line;
                drawTextAt("F4", fontSize, colLeftX() + 6f, cy, trimmed, 0.10f, 0.15f, 0.25f);
                cy -= lineH;
            }
            y -= (boxH + 4f);
        }

        void drawEquationBlock(String eqText) {
            float lineH = baseFont + 5f;
            ensureSpace(lineH + 10f);
            drawTextAt("F3", baseFont, colLeftX() + 18f, y - 2f, eqText, 0.05f, 0.20f, 0.45f);
            y -= (lineH + 6f);
        }

        void drawRuledLines(int count) {
            float spacing = 18f;
            ensureSpace(Math.min(count * spacing + 8f, 90f));
            for (int i = 0; i < count; i++) {
                ensureSpace(spacing);
                y -= spacing;
                current.append(String.format(Locale.US,
                        "0.68 0.72 0.78 RG 0.5 w %.2f %.2f m %.2f %.2f l S\n",
                        colLeftX(), y + 3f, colLeftX() + colWidth(), y + 3f));
            }
            y -= 6f;
        }

        void drawDivider() {
            ensureSpace(12f);
            current.append(String.format(Locale.US,
                    "0.75 0.78 0.82 RG 0.6 w %.2f %.2f m %.2f %.2f l S\n",
                    colLeftX(), y, colLeftX() + colWidth(), y));
            y -= 10f;
        }

        void drawAnswerSheetGrid() {
            float fullW = colWidth();
            float boxH = 82f;
            ensureSpace(boxH + 16f);
            float top = y - 4f;
            float bottom = top - boxH;

            current.append(String.format(Locale.US,
                    "0.97 0.98 1.00 rg %.2f %.2f %.2f %.2f re f 0.00 0.32 0.68 RG 0.8 w %.2f %.2f %.2f %.2f re S\n",
                    colLeftX(), bottom, fullW, boxH, colLeftX(), bottom, fullW, boxH));
            drawTextAt("F2", 9f, colLeftX() + 8f, top - 14f, "CARTÃO-RESPOSTA OFICIAL (PREENCHA COM CANETA AZUL OU PRETA)", 0.0f, 0.25f, 0.55f);

            for (int q = 1; q <= 10; q++) {
                int row = (q - 1) / 5;
                int col = (q - 1) % 5;
                float qx = colLeftX() + 10f + col * (fullW / 5f - 4f);
                float qy = top - 34f - row * 24f;
                drawTextAt("F2", 8f, qx, qy, String.format("%02d:", q), 0.15f, 0.18f, 0.22f);
                drawTextAt("F4", 7.8f, qx + 18f, qy, "(A)(B)(C)(D)(E)", 0.25f, 0.30f, 0.36f);
            }
            y = bottom - 12f;
        }

        private void drawTextAt(String fontKey, float size, float tx, float ty, String text, float r, float g, float b) {
            current.append(String.format(Locale.US,
                    "BT /%s %.2f Tf %.2f %.2f %.2f rg 1 0 0 1 %.2f %.2f Tm (%s) Tj ET\n",
                    fontKey, size, r, g, b, tx, ty, escapePdfString(text)));
        }

        private List<String> wrapText(String text, float maxWidth, float fontSize) {
            List<String> lines = new ArrayList<>();
            int maxChars = Math.max(18, (int) (maxWidth / (fontSize * 0.50f)));
            String[] words = text.split("\\s+");
            StringBuilder line = new StringBuilder();
            for (String w : words) {
                if (line.length() + w.length() + 1 > maxChars && !line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (!line.isEmpty()) line.append(' ');
                line.append(w);
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
            return lines;
        }

        private String escapePdfString(String input) {
            if (input == null) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < input.length(); i++) {
                char ch = input.charAt(i);
                if (ch == '\\' || ch == '(' || ch == ')') {
                    sb.append('\\').append(ch);
                } else if (ch >= 32 && ch <= 126) {
                    sb.append(ch);
                } else if (ch >= 160 && ch <= 255) {
                    // WinAnsi Latin-1 octal escape for Portuguese accented characters
                    sb.append(String.format("\\%03o", (int) ch));
                } else {
                    sb.append(switch (ch) {
                        case '—', '–' -> "-";
                        case '•' -> "*";
                        case '“', '”' -> "\"";
                        case '‘', '’' -> "'";
                        default -> " ";
                    });
                }
            }
            return sb.toString();
        }

        byte[] build() {
            int totalPages = pages.size();
            boolean footerEnabled = layout != null && boolAt(layout, false, "footer", "enabled");
            if (footerEnabled) {
                JsonNode ftr = layout.path("footer");
                boolean showRule = boolAt(ftr, true, "showTopRule");
                float[] fRgb = parseHexRgb(textAt(ftr, "textColor"), 0.42f, 0.46f, 0.52f);
                for (int i = 0; i < totalPages; i++) {
                    StringBuilder pg = pages.get(i);
                    Map<String, String> pageVars = new LinkedHashMap<>(vars);
                    pageVars.put("{{PAGINA}}", String.valueOf(i + 1));
                    pageVars.put("{{TOTAL_PAGINAS}}", String.valueOf(totalPages));

                    String left = interpolate(textAt(ftr, "leftText"), pageVars);
                    String center = interpolate(textAt(ftr, "centerText"), pageVars);
                    String right = interpolate(textAt(ftr, "rightText"), pageVars);
                    String combined = String.join("  |  ",
                            Arrays.asList(left, center, right).stream().filter(s -> !s.isBlank()).toList());

                    if (showRule) {
                        pg.append(String.format(Locale.US,
                                "0.80 0.84 0.88 RG 0.5 w %.2f %.2f m %.2f %.2f l S\n",
                                marginLeft, marginBottom + 14f, pageW - marginRight, marginBottom + 14f));
                    }
                    if (!combined.isBlank()) {
                        pg.append(String.format(Locale.US,
                                "BT /F1 8.00 Tf %.3f %.3f %.3f rg 1 0 0 1 %.2f %.2f Tm (%s) Tj ET\n",
                                fRgb[0], fRgb[1], fRgb[2], marginLeft, marginBottom + 2f, escapePdfString(combined)));
                    }
                }
            }

            // Build PDF object table
            List<byte[]> objects = new ArrayList<>();
            // 1: Catalog, 2: Pages, 3..6: Fonts (F1 Helvetica, F2 Helvetica-Bold, F3 Helvetica-Oblique, F4 Courier)
            objects.add(null); // placeholder 1
            objects.add(null); // placeholder 2
            objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
            objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
            objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
            objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));

            List<Integer> pageObjIds = new ArrayList<>();
            for (StringBuilder pg : pages) {
                byte[] streamBytes = pg.toString().getBytes(StandardCharsets.ISO_8859_1);
                int contentObjId = objects.size() + 1;
                ByteArrayOutputStream contentObj = new ByteArrayOutputStream();
                try {
                    contentObj.write(("<< /Length " + streamBytes.length + " >>\nstream\n").getBytes(StandardCharsets.US_ASCII));
                    contentObj.write(streamBytes);
                    contentObj.write("\nendstream".getBytes(StandardCharsets.US_ASCII));
                } catch (IOException ignored) {
                }
                objects.add(contentObj.toByteArray());

                int pageObjId = objects.size() + 1;
                String pageDict = String.format(Locale.US,
                        "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R /F4 6 0 R >> >> /Contents %d 0 R >>",
                        pageW, pageH, contentObjId);
                objects.add(pageDict.getBytes(StandardCharsets.US_ASCII));
                pageObjIds.add(pageObjId);
            }

            StringBuilder kids = new StringBuilder();
            for (Integer id : pageObjIds) {
                kids.append(id).append(" 0 R ");
            }
            objects.set(0, "<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));
            objects.set(1, ("<< /Type /Pages /Kids [ " + kids + "] /Count " + pageObjIds.size() + " >>").getBytes(StandardCharsets.US_ASCII));

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            List<Integer> offsets = new ArrayList<>();
            try {
                out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
                for (int i = 0; i < objects.size(); i++) {
                    offsets.add(out.size());
                    out.write(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.US_ASCII));
                    out.write(objects.get(i));
                    out.write("\nendobj\n".getBytes(StandardCharsets.US_ASCII));
                }
                int xrefPos = out.size();
                out.write(("xref\n0 " + (objects.size() + 1) + "\n").getBytes(StandardCharsets.US_ASCII));
                out.write("0000000000 65535 f \n".getBytes(StandardCharsets.US_ASCII));
                for (int off : offsets) {
                    out.write(String.format(Locale.US, "%010d 00000 n \n", off).getBytes(StandardCharsets.US_ASCII));
                }
                out.write(("trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF")
                        .getBytes(StandardCharsets.US_ASCII));
            } catch (IOException ignored) {
            }
            return out.toByteArray();
        }
    }
}
