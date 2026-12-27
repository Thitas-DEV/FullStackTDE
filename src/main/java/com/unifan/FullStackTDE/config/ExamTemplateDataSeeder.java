package com.unifan.FullStackTDE.config;

import com.unifan.FullStackTDE.model.ExamTemplate;
import com.unifan.FullStackTDE.repository.ExamTemplateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(3)
public class ExamTemplateDataSeeder implements CommandLineRunner {

    private final ExamTemplateRepository examTemplateRepository;

    public ExamTemplateDataSeeder(ExamTemplateRepository examTemplateRepository) {
        this.examTemplateRepository = examTemplateRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (examTemplateRepository.count() > 0) {
            return;
        }

        List<ExamTemplate> defaults = List.of(
                ExamTemplate.builder()
                        .code("UNIFAN-PADRAO")
                        .name("Padrão Institucional UNIFAN")
                        .description("Modelo oficial da universidade em 1 coluna (A4, 11pt) com cabeçalho institucional, suporte completo a questões objetivas, discursivas pautadas e folha de respostas.")
                        .category("INSTITUCIONAL")
                        .paperSize("A4")
                        .columnsCount(1)
                        .fontSizePt(11)
                        .institutionName("Centro Universitário Nobre — UNIFAN")
                        .headerInstructions("Leia atentamente todas as questões antes de responder. Utilize caneta esferográfica azul ou preta. Não é permitido o uso de celulares ou materiais de consulta.")
                        .enabledQuestionPresets("MULTI_CHOICE_5,PARAGRAPH_LINED,AFFIRMATIVE_VF,ASSERTION_REASON,MULTIPLE_ANSWER_ROMAN,NUMERICAL_CALC")
                        .includeAnswerSheet(true)
                        .includeGradingRubric(false)
                        .active(true)
                        .universityDefault(true)
                        .latexSource("""
                                \\documentclass[11pt,a4paper]{article}
                                \\usepackage[utf8]{inputenc}
                                \\usepackage[T1]{fontenc}
                                \\usepackage[brazil]{babel}
                                \\usepackage[margin=2cm]{geometry}
                                \\usepackage{amsmath,amssymb,graphicx,booktabs,enumitem,listings}

                                \\newcommand{\\linhasresposta}[1]{\\par\\vspace{0.3cm}\\foreach \\n in {1,...,#1}{\\noindent\\rule{\\linewidth}{0.4pt}\\\\[0.55cm]}}
                                \\newcommand{\\questao}[1]{\\section*{#1}}

                                \\begin{document}
                                \\begin{center}
                                  \\textbf{\\large {{INSTITUICAO}}}\\\\
                                  \\textbf{{{TIPO_PROVA}} — {{CURSO}} ({{SEMESTRE}})}\\\\
                                  Disciplina: {{DISCIPLINA}} | Prof.: {{PROFESSOR}} | Valor: {{VALOR_MAXIMO}}
                                \\end{center}
                                \\hrule

                                \\textbf{Instruções:} {{INSTRUCOES}}

                                {{QUESTOES}}

                                {{FOLHA_RESPOSTA}}
                                \\end{document}
                                """)
                        .build(),

                ExamTemplate.builder()
                        .code("ENADE-OFICIAL")
                        .name("Padrão ENADE — Avaliação Nacional")
                        .description("Estrutura alinhada ao INEP/ENADE com textos-base, questões de Asserção-Razão (PORQUE), Múltipla Resposta com itens romanos e discursivas com rubrica.")
                        .category("ENADE")
                        .paperSize("A4")
                        .columnsCount(1)
                        .fontSizePt(11)
                        .institutionName("Centro Universitário Nobre — UNIFAN")
                        .headerInstructions("Avaliação no formato ENADE. Para questões de Asserção-Razão, avalie a veracidade das duas proposições e a relação causal expressa pela palavra PORQUE.")
                        .enabledQuestionPresets("ASSERTION_REASON,MULTIPLE_ANSWER_ROMAN,CASE_STUDY,MULTI_CHOICE_5,PARAGRAPH_LINED")
                        .includeAnswerSheet(true)
                        .includeGradingRubric(true)
                        .active(true)
                        .universityDefault(false)
                        .latexSource("""
                                \\documentclass[11pt,a4paper]{article}
                                \\usepackage[utf8]{inputenc}
                                \\usepackage[T1]{fontenc}
                                \\usepackage[brazil]{babel}
                                \\usepackage[margin=2cm]{geometry}
                                \\usepackage{amsmath,amssymb,booktabs,enumitem}

                                \\newcommand{\\linhasresposta}[1]{\\par\\vspace{0.3cm}\\noindent\\rule{\\linewidth}{0.4pt}}

                                \\begin{document}
                                \\begin{center}
                                  \\textbf{\\large {{INSTITUICAO}} — SIMULADO / PADRÃO ENADE}\\\\
                                  Curso: {{CURSO}} | Disciplina: {{DISCIPLINA}} | Data: {{DATA}}
                                \\end{center}
                                \\hrule

                                \\textbf{Orientações ENADE:} {{INSTRUCOES}}

                                {{QUESTOES}}

                                {{FOLHA_RESPOSTA}}

                                {{GABARITO}}
                                \\end{document}
                                """)
                        .build(),

                ExamTemplate.builder()
                        .code("ENEM-2COL")
                        .name("Padrão ENEM / Vestibular (2 Colunas)")
                        .description("Layout compacto em 2 colunas (A4, 10pt) com divisor vertical, ideal para avaliações extensas de múltipla escolha com cartão-resposta óptico.")
                        .category("ENEM")
                        .paperSize("A4")
                        .columnsCount(2)
                        .fontSizePt(10)
                        .institutionName("Centro Universitário Nobre — UNIFAN")
                        .headerInstructions("Caderno de provas em duas colunas. Transcreva suas respostas para o Cartão-Resposta oficial antes do término do tempo regulamentar.")
                        .enabledQuestionPresets("MULTI_CHOICE_5,IMAGE_FIGURE,TABLE_DATA,CASE_STUDY")
                        .includeAnswerSheet(true)
                        .includeGradingRubric(false)
                        .active(true)
                        .universityDefault(false)
                        .latexSource("""
                                \\documentclass[10pt,a4paper,twocolumn]{article}
                                \\usepackage[utf8]{inputenc}
                                \\usepackage[T1]{fontenc}
                                \\usepackage[brazil]{babel}
                                \\usepackage[margin=1.6cm]{geometry}
                                \\usepackage{amsmath,amssymb,graphicx,booktabs,enumitem}
                                \\setlength{\\columnsep}{0.7cm}
                                \\setlength{\\columnseprule}{0.4pt}

                                \\begin{document}
                                \\textbf{{{INSTITUICAO}} — {{CURSO}}}\\\\
                                {{DISCIPLINA}} | {{TIPO_PROVA}} | {{DATA}}
                                \\hrule

                                {{QUESTOES}}

                                {{FOLHA_RESPOSTA}}
                                \\end{document}
                                """)
                        .build(),

                ExamTemplate.builder()
                        .code("EXATAS-CALCULO")
                        .name("Padrão Exatas, Engenharia e Computação")
                        .description("Modelo voltado para cursos de Engenharia e Computação com ambientes para equações matemáticas (amsmath), algoritmos/código-fonte (listings), tabelas técnicas e questões numéricas.")
                        .category("EXATAS")
                        .paperSize("A4")
                        .columnsCount(1)
                        .fontSizePt(11)
                        .institutionName("Centro Universitário Nobre — UNIFAN")
                        .headerInstructions("Apresente o desenvolvimento completo dos cálculos e a unidade de medida nas questões numéricas. Permitido uso de calculadora científica não programável.")
                        .enabledQuestionPresets("NUMERICAL_CALC,CODE_BLOCK,MATH_EQUATION,TABLE_DATA,MULTI_CHOICE_4,PARAGRAPH_LINED")
                        .includeAnswerSheet(false)
                        .includeGradingRubric(true)
                        .active(true)
                        .universityDefault(false)
                        .latexSource("""
                                \\documentclass[11pt,a4paper]{article}
                                \\usepackage[utf8]{inputenc}
                                \\usepackage[T1]{fontenc}
                                \\usepackage[brazil]{babel}
                                \\usepackage[margin=2cm]{geometry}
                                \\usepackage{amsmath,amssymb,listings,booktabs,enumitem}

                                \\begin{document}
                                \\begin{center}
                                  \\textbf{\\large {{INSTITUICAO}} — EXATAS E ENGENHARIA}\\\\
                                  Curso: {{CURSO}} | Disciplina: {{DISCIPLINA}} | Valor: {{VALOR_MAXIMO}}
                                \\end{center}
                                \\hrule

                                \\textbf{Instruções Técnicas:} {{INSTRUCOES}}

                                {{QUESTOES}}
                                \\end{document}
                                """)
                        .build(),

                ExamTemplate.builder()
                        .code("ADAPTADA-14PT")
                        .name("Padrão Prova Adaptada (Acessibilidade 14pt)")
                        .description("Modelo inclusivo de alta legibilidade com fonte ampliada (14pt), coluna única, margens generosas e alto espaçamento entre alternativas e linhas de resposta.")
                        .category("ADAPTADA")
                        .paperSize("A4")
                        .columnsCount(1)
                        .fontSizePt(14)
                        .institutionName("Centro Universitário Nobre — UNIFAN")
                        .headerInstructions("Avaliação com formatação adaptada (fonte ampliada 14pt e espaçamento estendido). Caso necessite de tempo adicional ou folha suplementar, solicite ao docente aplicador.")
                        .enabledQuestionPresets("MULTI_CHOICE_4,AFFIRMATIVE_VF,PARAGRAPH_LINED,CLOZE_BLANKS")
                        .includeAnswerSheet(false)
                        .includeGradingRubric(false)
                        .active(true)
                        .universityDefault(false)
                        .latexSource("""
                                \\documentclass[14pt,a4paper]{extarticle}
                                \\usepackage[utf8]{inputenc}
                                \\usepackage[T1]{fontenc}
                                \\usepackage[brazil]{babel}
                                \\usepackage[margin=2.2cm]{geometry}
                                \\usepackage{setspace,enumitem}
                                \\onehalfspacing

                                \\begin{document}
                                \\textbf{\\Large {{INSTITUICAO}}}\\\\
                                \\textbf{Avaliação Adaptada — {{CURSO}} | {{DISCIPLINA}}}
                                \\hrule

                                {{INSTRUCOES}}

                                {{QUESTOES}}
                                \\end{document}
                                """)
                        .build()
        );

        examTemplateRepository.saveAll(defaults);
    }
}
