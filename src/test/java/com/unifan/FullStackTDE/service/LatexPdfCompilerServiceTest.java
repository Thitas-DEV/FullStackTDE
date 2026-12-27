package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.ExamTemplateCompileRequestDTO;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LatexPdfCompilerServiceTest {

    private final LatexPdfCompilerService service = new LatexPdfCompilerService();

    @Test
    void shouldCompileValidPdfWithResolvedPlaceholdersAndPresets() {
        ExamTemplateCompileRequestDTO request = ExamTemplateCompileRequestDTO.builder()
                .name("Padrão ENADE Oficial")
                .code("ENADE-OFICIAL")
                .institutionName("Centro Universitário Nobre — UNIFAN")
                .courseName("Engenharia de Software")
                .paperSize("A4")
                .columnsCount(1)
                .fontSizePt(11)
                .headerInstructions("Leia atentamente todas as questões.")
                .includeAnswerSheet(true)
                .includeGradingRubric(true)
                .enabledQuestionPresets(List.of("MULTI_CHOICE_5", "PARAGRAPH_LINED", "ASSERTION_REASON", "CODE_BLOCK"))
                .latexSource("""
                        \\documentclass[11pt,a4paper]{article}
                        \\begin{document}
                        \\section*{{{INSTITUICAO}} — {{CURSO}}}
                        {{QUESTOES}}
                        {{FOLHA_RESPOSTA}}
                        \\end{document}
                        """)
                .build();

        LatexPdfCompilerService.CompiledPdfResult result = service.compilePreview(request);

        assertNotNull(result);
        assertNotNull(result.pdfBytes());
        assertTrue(result.pdfBytes().length > 500, "Generated PDF should have non-trivial size");

        String pdfHeader = new String(result.pdfBytes(), 0, 8, StandardCharsets.US_ASCII);
        assertTrue(pdfHeader.startsWith("%PDF-1."), "Output must start with PDF magic header");

        String pdfTail = new String(result.pdfBytes(), Math.max(0, result.pdfBytes().length - 16),
                Math.min(16, result.pdfBytes().length), StandardCharsets.US_ASCII);
        assertTrue(pdfTail.contains("%%EOF"), "Output must end with PDF EOF marker");

        assertTrue(result.resolvedLatex().contains("Engenharia de Software"));
        assertTrue(result.resolvedLatex().contains("PORQUE"));
        assertTrue(result.resolvedLatex().contains("\\linhasresposta{5}"));
    }

    @Test
    void shouldSupportTwoColumnLayoutPdfGeneration() {
        ExamTemplateCompileRequestDTO request = ExamTemplateCompileRequestDTO.builder()
                .name("ENEM 2 Colunas")
                .code("ENEM-2COL")
                .paperSize("A4")
                .columnsCount(2)
                .fontSizePt(10)
                .includeAnswerSheet(true)
                .enabledQuestionPresets(List.of("MULTI_CHOICE_5", "AFFIRMATIVE_VF", "NUMERICAL_CALC"))
                .latexSource("\\begin{document}\n{{QUESTOES}}\n\\end{document}")
                .build();

        LatexPdfCompilerService.CompiledPdfResult result = service.compilePreview(request);
        assertNotNull(result.pdfBytes());
        assertTrue(new String(result.pdfBytes(), 0, 8, StandardCharsets.US_ASCII).startsWith("%PDF-1."));
    }

    @Test
    void shouldCompileWithDynamicLayoutConfigAndOptionalHeader() {
        String layoutJson = """
                {
                  "version": 1,
                  "page": {
                    "orientation": "portrait",
                    "marginTopMm": 20, "marginRightMm": 20, "marginBottomMm": 20, "marginLeftMm": 20,
                    "border": { "style": "double", "widthPt": 1.5, "color": "#1e3a8a", "insetMm": 8 }
                  },
                  "header": {
                    "enabled": true,
                    "mode": "builder",
                    "style": "filled-banner",
                    "accentColor": "#1e3a8a",
                    "backgroundColor": "#eff6ff",
                    "textColor": "#0f172a",
                    "titleTemplate": "{{INSTITUICAO}}",
                    "subtitleTemplate": "{{CURSO}}",
                    "metaLineTemplate": "{{DISCIPLINA}}",
                    "studentFields": [{"id": "a", "label": "Nome", "width": "half", "placeholder": ""}],
                    "showInstructions": true,
                    "instructionsTitle": "Regras:"
                  },
                  "footer": {
                    "enabled": true,
                    "mode": "builder",
                    "leftText": "{{CODIGO_MODELO}}",
                    "rightText": "Pág {{PAGINA}}/{{TOTAL_PAGINAS}}",
                    "showTopRule": true
                  },
                  "questions": {
                    "accentColor": "#1e3a8a"
                  }
                }
                """;

        ExamTemplateCompileRequestDTO request = ExamTemplateCompileRequestDTO.builder()
                .name("Modelo Dinâmico")
                .code("DIN-01")
                .paperSize("A4")
                .columnsCount(1)
                .fontSizePt(11)
                .includeAnswerSheet(false)
                .enabledQuestionPresets(List.of("MULTI_CHOICE_5"))
                .latexSource("\\begin{document}\n{{QUESTOES}}\n\\end{document}")
                .layoutConfig(layoutJson)
                .build();

        LatexPdfCompilerService.CompiledPdfResult result = service.compilePreview(request);
        assertNotNull(result.pdfBytes());
        assertTrue(new String(result.pdfBytes(), 0, 8, StandardCharsets.US_ASCII).startsWith("%PDF-1."));
    }
}
