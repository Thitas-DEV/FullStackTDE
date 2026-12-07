package com.unifan.FullStackTDE.config;

import com.unifan.FullStackTDE.model.*;
import com.unifan.FullStackTDE.model.enums.*;
import com.unifan.FullStackTDE.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@Order(2)
public class DevDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final CourseSubjectRepository courseSubjectRepository;
    private final SubtopicRepository subtopicRepository;
    private final QuestionRepository questionRepository;
    private final QuestionAlternativeRepository alternativeRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            UserRepository userRepository,
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            CourseSubjectRepository courseSubjectRepository,
            SubtopicRepository subtopicRepository,
            QuestionRepository questionRepository,
            QuestionAlternativeRepository alternativeRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.courseSubjectRepository = courseSubjectRepository;
        this.subtopicRepository = subtopicRepository;
        this.questionRepository = questionRepository;
        this.alternativeRepository = alternativeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. 5 Cursos
        Course engSoftware = saveCourse("Engenharia de Software",
                "Formação em arquitetura, processos ágeis, testes e qualidade de software.");
        Course engComp = saveCourse("Engenharia da Computação",
                "Integração entre hardware, sistemas embarcados, redes e computação avançada.");
        Course fisioterapia = saveCourse("Fisioterapia",
                "Reabilitação cinético-funcional, biomecânica e promoção da saúde motora.");
        Course medicina = saveCourse("Medicina",
                "Ciências médicas básicas e clínicas voltadas ao diagnóstico e cuidado integral.");
        Course direito = saveCourse("Direito",
                "Formação jurídica multidisciplinar em direito público, privado e processo.");

        List<Course> allCourses = List.of(engSoftware, engComp, fisioterapia, medicina, direito);

        // 2. Disciplinas de nome único (com compartilhamento entre cursos)
        Subject bancoDados = saveSubject("Banco de Dados", 80, Shift.NOTURNO,
                "Modelagem relacional, SQL avançado, indexação e transações.");
        Subject algoritmos = saveSubject("Algoritmos e Estruturas de Dados", 80, Shift.NOTURNO,
                "Complexidade assintótica, árvores, grafos e programação dinâmica.");
        Subject reqSoftware = saveSubject("Engenharia de Requisitos", 60, Shift.NOTURNO,
                "Elicitação, modelagem, priorização e rastreabilidade de requisitos.");
        Subject arqSoftware = saveSubject("Arquitetura de Software", 60, Shift.NOTURNO,
                "Estilos arquiteturais, microsserviços, escalabilidade e qualidade.");
        Subject embarcados = saveSubject("Sistemas Embarcados", 80, Shift.NOTURNO,
                "Microcontroladores, tempo real, barramentos e firmware.");
        Subject redes = saveSubject("Redes de Computadores", 60, Shift.NOTURNO,
                "Modelo TCP/IP, roteamento, segurança de redes e protocolos.");
        Subject anatomia = saveSubject("Anatomia Humana", 100, Shift.VESPERTINO,
                "Estudo macroscópico e sistêmico das estruturas do corpo humano.");
        Subject biomecanica = saveSubject("Cinesiologia e Biomecânica", 60, Shift.VESPERTINO,
                "Análise mecânica do movimento humano e alavancas articulares.");
        Subject fisioOrtopedica = saveSubject("Fisioterapia Ortopédica", 80, Shift.VESPERTINO,
                "Avaliação e reabilitação de lesões musculoesqueléticas.");
        Subject fisiologia = saveSubject("Fisiologia Médica", 100, Shift.VESPERTINO,
                "Funcionamento integrado dos sistemas cardiovascular, respiratório e renal.");
        Subject farmacologia = saveSubject("Farmacologia Clínica", 80, Shift.VESPERTINO,
                "Farmacocinética, farmacodinâmica e terapêutica medicamentosa.");
        Subject dirConstitucional = saveSubject("Direito Constitucional", 80, Shift.NOTURNO,
                "Teoria da Constituição, direitos fundamentais e controle de constitucionalidade.");
        Subject dirCivil = saveSubject("Direito Civil", 80, Shift.NOTURNO,
                "Obrigações, contratos, responsabilidade civil e direito das coisas.");
        Subject dirPenal = saveSubject("Direito Penal", 80, Shift.NOTURNO,
                "Teoria do delito, tipicidade, ilicitude, culpabilidade e penas.");

        List<Subject> allSubjects = List.of(
                bancoDados, algoritmos, reqSoftware, arqSoftware, embarcados, redes,
                anatomia, biomecanica, fisioOrtopedica, fisiologia, farmacologia,
                dirConstitucional, dirCivil, dirPenal
        );

        // Vínculos Curso <-> Disciplina (incluindo disciplinas compartilhadas)
        linkCourseSubject(engSoftware, bancoDados);
        linkCourseSubject(engSoftware, algoritmos);
        linkCourseSubject(engSoftware, reqSoftware);
        linkCourseSubject(engSoftware, arqSoftware);

        linkCourseSubject(engComp, bancoDados);
        linkCourseSubject(engComp, algoritmos);
        linkCourseSubject(engComp, embarcados);
        linkCourseSubject(engComp, redes);

        linkCourseSubject(fisioterapia, anatomia);
        linkCourseSubject(fisioterapia, biomecanica);
        linkCourseSubject(fisioterapia, fisioOrtopedica);

        linkCourseSubject(medicina, anatomia);
        linkCourseSubject(medicina, fisiologia);
        linkCourseSubject(medicina, farmacologia);

        linkCourseSubject(direito, dirConstitucional);
        linkCourseSubject(direito, dirCivil);
        linkCourseSubject(direito, dirPenal);

        // 3. 3 Usuários (1 por nível — senha: senha123)
        String encodedPass = passwordEncoder.encode("senha123");

        userRepository.save(User.builder()
                .name("Administrador Unifan")
                .email("admin@unifan.com")
                .password(encodedPass)
                .role(UserRole.ADMIN)
                .build());

        User coordenador = userRepository.save(User.builder()
                .name("Coordenador Acadêmico")
                .email("coordenador@unifan.com")
                .password(encodedPass)
                .role(UserRole.COORDENADOR)
                .courses(new ArrayList<>(allCourses))
                .subjects(new ArrayList<>(allSubjects))
                .build());

        User professor = userRepository.save(User.builder()
                .name("Professor Docente")
                .email("professor@unifan.com")
                .password(encodedPass)
                .role(UserRole.PROFESSOR)
                .courses(new ArrayList<>(allCourses))
                .subjects(new ArrayList<>(allSubjects))
                .build());

        // 4. Questões em cada disciplina — TODAS em AWAIT_REVISION (para aprovação)
        // Alternando autores (professor / coordenador) para permitir testar revisão por pares
        seedMcq(professor, bancoDados, "Normalização e Formas Normais",
                "Eliminação de Dependência Transitiva na 3ª Forma Normal",
                "Em um projeto de banco de dados relacional, uma tabela já está na **2ª Forma Normal (2FN)**. Qual condição adicional deve ser satisfeita para que ela atinja a **3ª Forma Normal (3FN)**?",
                QuestionDifficulty.MEDIUM, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "Todos os atributos devem ser atômicos e sem grupos repetitivos.", "Define a 1FN, não a 3FN.", false),
                        alt("B", "Nenhum atributo não-chave pode depender transitivamente da chave primária.", "Definição exata da 3FN.", true),
                        alt("C", "A tabela deve possuir obrigatoriamente chave primária composta.", "Chave composta não é requisito de normalização.", false),
                        alt("D", "Todas as colunas devem possuir índice B+ Tree.", "Indexação é decisão física, não forma normal.", false),
                        alt("E", "A tabela não pode conter chaves estrangeiras.", "Chaves estrangeiras são esperadas na 3FN.", false)
                ));
        seedDiscursive(coordenador, bancoDados, "Transações e Isolamento",
                "Propriedades ACID e Controle de Concorrência MVCC",
                "Explique como o **MVCC (Multi-Version Concurrency Control)** no PostgreSQL evita bloqueios entre leitores e escritores e indique qual propriedade ACID ele protege diretamente.",
                QuestionDifficulty.HARD, BloomLevel.ANALYZE,
                "O MVCC mantém múltiplas versões de tuplas com identificadores de transação (xmin/xmax), permitindo que leituras acessem um snapshot consistente sem bloquear escritas concorrentes, garantindo principalmente o Isolamento (I).",
                "50% explicação de snapshots/versões de tupla; 30% ausência de lock leitura-escrita; 20% vínculo correto com Isolamento.");

        seedMcq(professor, algoritmos, "Complexidade Assintótica",
                "Complexidade do Algoritmo de Dijkstra com Heap Binário",
                "Dado um grafo direcionado $G=(V,E)$ com pesos não negativos representado por listas de adjacência, qual a complexidade de tempo do algoritmo de **Dijkstra** utilizando uma fila de prioridade baseada em heap binário?",
                QuestionDifficulty.MEDIUM, BloomLevel.APPLY,
                List.of(
                        alt("A", "$O(|V| + |E|)$", "Complexidade de BFS/DFS sem pesos.", false),
                        alt("B", "$O((|V| + |E|) \\log |V|)$", "Cada extração e relaxamento custa $O(\\log |V|)$.", true),
                        alt("C", "$O(|V|^3)$", "Complexidade de Floyd-Warshall.", false),
                        alt("D", "$O(|E|^2)$", "Superestima o custo com heap binário.", false),
                        alt("E", "$O(\\log |E|)$", "Não percorre todos os vértices/arestas.", false)
                ));
        seedMcq(professor, algoritmos, "Estruturas de Dados",
                "Balanceamento em Árvores AVL",
                "Em uma **Árvore AVL**, qual é o intervalo permitido para o fator de balanceamento de qualquer nó após uma operação de inserção ou remoção?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "$\\{-1, 0, +1\\}$", "Definição invariante de uma árvore AVL.", true),
                        alt("B", "$\\{-2, -1, 0, +1, +2\\}$", "Fator ±2 dispara rotação imediata.", false),
                        alt("C", "$\\{0, +1\\}$", "Restrição excessiva; subárvore direita também pode ser maior.", false),
                        alt("D", "Qualquer inteiro par.", "Incorreto.", false),
                        alt("E", "Apenas $0$.", "Somente árvores perfeitamente cheias teriam fator 0 em todos os nós.", false)
                ));

        seedMcq(professor, reqSoftware, "Requisitos Funcionais e Não Funcionais",
                "Classificação de Requisito de Desempenho",
                "O requisito *\"O sistema deve responder a 95% das consultas ao catálogo em menos de 300 ms sob carga de 500 usuários simultâneos\"* classifica-se como:",
                QuestionDifficulty.EASY, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "Requisito Funcional de Domínio", "Descreve atributo de qualidade, não funcionalidade.", false),
                        alt("B", "Requisito Não Funcional de Desempenho", "Define tempo de resposta e vazão mensuráveis.", true),
                        alt("C", "Regra de Negócio Fiscal", "Não trata de legislação ou política comercial.", false),
                        alt("D", "Caso de Uso Secundário", "Não é um fluxo funcional.", false),
                        alt("E", "Restrição de Interface Gráfica", "Não especifica layout visual.", false)
                ));
        seedDiscursive(professor, reqSoftware, "Elicitação de Requisitos",
                "Rastreabilidade Bidirecional de Requisitos",
                "Diferencie **rastreabilidade para frente** e **rastreabilidade para trás** em um projeto de software e explique seu impacto na análise de mudanças.",
                QuestionDifficulty.MEDIUM, BloomLevel.ANALYZE,
                "Rastreabilidade para trás liga o requisito à sua origem (stakeholder/objetivo de negócio); para frente liga o requisito a artefatos derivados (arquitetura, código, testes), permitindo avaliar impacto completo antes de aprovar mudanças.",
                "50% diferenciação correta; 50% justificativa prática para análise de impacto.");

        seedMcq(professor, arqSoftware, "Microsserviços e Resiliência",
                "Função do Padrão Circuit Breaker",
                "Em arquiteturas distribuídas baseadas em microsserviços, qual é o objetivo principal do padrão **Circuit Breaker**?",
                QuestionDifficulty.MEDIUM, BloomLevel.APPLY,
                List.of(
                        alt("A", "Criptografar tráfego TLS entre serviços.", "Função de mTLS/service mesh.", false),
                        alt("B", "Interromper chamadas repetidas a um serviço degradado evitando falhas em cascata.", "Objetivo exato do Circuit Breaker.", true),
                        alt("C", "Substituir o banco de dados relacional por cache.", "Não substitui persistência.", false),
                        alt("D", "Compilar código-fonte em tempo de execução.", "Não relacionado.", false),
                        alt("E", "Gerar documentação OpenAPI automaticamente.", "Não relacionado.", false)
                ));
        seedMcq(professor, arqSoftware, "Arquitetura Limpa",
                "Regra de Dependência na Clean Architecture",
                "Segundo a **Clean Architecture**, em qual direção devem apontar as dependências entre camadas?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Das camadas externas (frameworks/UI) para o núcleo de regras de negócio.", "Regra da Dependência.", true),
                        alt("B", "Das entidades de domínio diretamente para os drivers de banco.", "Viola o desacoplamento do domínio.", false),
                        alt("C", "Bidirecionalmente entre todas as camadas.", "Cria acoplamento circular.", false),
                        alt("D", "Apenas entre controllers e tabelas SQL.", "Ignora casos de uso.", false),
                        alt("E", "De forma aleatória conforme a linguagem.", "Incorreto.", false)
                ));

        seedMcq(professor, embarcados, "Interrupções e Tempo Real",
                "Boas Práticas em Rotinas de Serviço de Interrupção (ISR)",
                "Ao programar firmware para microcontroladores, por que uma **ISR (Interrupt Service Routine)** deve ser curta e evitar chamadas bloqueantes?",
                QuestionDifficulty.MEDIUM, BloomLevel.ANALYZE,
                List.of(
                        alt("A", "Para reduzir a latência de outras interrupções e evitar perda de eventos críticos.", "Mantém determinismo temporal.", true),
                        alt("B", "Porque microcontroladores não possuem memória RAM.", "Possuem SRAM limitada.", false),
                        alt("C", "Porque o compilador C proíbe loops dentro de funções.", "Não proíbe.", false),
                        alt("D", "Para aumentar o consumo de energia da bateria.", "O objetivo é o oposto.", false),
                        alt("E", "Porque ISRs só executam uma única vez no boot.", "Executam a cada evento.", false)
                ));
        seedMcq(professor, embarcados, "Comunicação Serial",
                "Barramento I2C vs SPI",
                "Qual característica distingue o barramento **I2C** do protocolo **SPI** em sistemas embarcados?",
                QuestionDifficulty.EASY, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "O I2C utiliza apenas duas linhas (SDA e SCL) com endereçamento por software.", "Característica central do I2C.", true),
                        alt("B", "O I2C exige um pino Chip Select dedicado para cada periférico.", "Isso é típico do SPI.", false),
                        alt("C", "O I2C é exclusivamente full-duplex com 4 fios.", "I2C é half-duplex com 2 fios.", false),
                        alt("D", "O SPI não utiliza sinal de clock.", "SPI é síncrono (SCLK).", false),
                        alt("E", "Ambos são protocolos sem fio.", "São barramentos físicos cabeados.", false)
                ));

        seedMcq(professor, redes, "Camada de Transporte",
                "Diferença Fundamental entre TCP e UDP",
                "Qual das alternativas descreve corretamente uma diferença entre os protocolos **TCP** e **UDP**?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "TCP é orientado à conexão com garantia de entrega ordenada; UDP é não orientado à conexão e de menor sobrecarga.", "Definição correta.", true),
                        alt("B", "UDP executa handshake de 3 vias antes de enviar pacotes.", "Handshake de 3 vias é do TCP.", false),
                        alt("C", "TCP opera na camada física do modelo OSI.", "Opera na camada de transporte.", false),
                        alt("D", "UDP retransmite automaticamente pacotes perdidos.", "Não possui retransmissão nativa.", false),
                        alt("E", "TCP não suporta controle de congestionamento.", "Possui controle de congestionamento.", false)
                ));
        seedMcq(professor, redes, "Endereçamento IP",
                "Quantidade de Hosts Úteis em Sub-rede /26",
                "Quantos endereços IPv4 **utilizáveis por hosts** existem em uma sub-rede com máscara `/26`?",
                QuestionDifficulty.MEDIUM, BloomLevel.APPLY,
                List.of(
                        alt("A", "64", "Inclui rede e broadcast.", false),
                        alt("B", "62", "$2^6 - 2 = 62$ endereços utilizáveis.", true),
                        alt("C", "30", "Corresponde a `/27`.", false),
                        alt("D", "126", "Corresponde a `/25`.", false),
                        alt("E", "254", "Corresponde a `/24`.", false)
                ));

        seedMcq(professor, anatomia, "Sistema Musculoesquelético",
                "Músculos do Manguito Rotador",
                "Qual grupo muscular compõe o **manguito rotador**, responsável pela estabilização dinâmica da articulação glenoumeral?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Supraespinal, infraespinal, redondo menor e subescapular.", "Os 4 músculos clássicos do manguito rotador.", true),
                        alt("B", "Deltoide, bíceps braquial, tríceps e peitoral maior.", "Músculos superficiais, não compõem o manguito.", false),
                        alt("C", "Trapézio, romboide maior, elevador da escápula e serrátil.", "Estabilizadores escapulares.", false),
                        alt("D", "Redondo maior, latíssimo do dorso e coracobraquial.", "Não integram o manguito rotador.", false),
                        alt("E", "Braquial, braquiorradial e pronador redondo.", "Musculatura do cotovelo/antebraço.", false)
                ));
        seedMcq(professor, anatomia, "Sistema Cardiovascular",
                "Valva Atrioventricular Esquerda",
                "Qual estrutura valvar separa o **átrio esquerdo** do **ventrículo esquerdo** no coração humano?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Valva tricúspide", "Separa átrio e ventrículo direitos.", false),
                        alt("B", "Valva mitral (bicúspide)", "Separa átrio esquerdo e ventrículo esquerdo.", true),
                        alt("C", "Valva semilunar pulmonar", "Saída do ventrículo direito.", false),
                        alt("D", "Valva semilunar aórtica", "Saída do ventrículo esquerdo.", false),
                        alt("E", "Forame oval", "Comunicação interatrial fetal.", false)
                ));

        seedMcq(professor, biomecanica, "Alavancas Biomecânicas",
                "Alavanca de 3ª Classe na Flexão de Cotovelo",
                "Durante a flexão do cotovelo realizada pelo músculo bíceps braquial segurando um haltere na mão, qual classe de alavanca biomecânica predomina?",
                QuestionDifficulty.MEDIUM, BloomLevel.APPLY,
                List.of(
                        alt("A", "Alavanca de 1ª classe (interfixa)", "Eixo no meio (ex: articulação atlanto-occipital).", false),
                        alt("B", "Alavanca de 2ª classe (inter-resistente)", "Resistência no meio (ex: flexão plantar em pé).", false),
                        alt("C", "Alavanca de 3ª classe (interpotente)", "Força muscular aplicada entre o eixo (cotovelo) e a resistência (mão).", true),
                        alt("D", "Sistema de polia fixa sem momento angular", "Incorreto.", false),
                        alt("E", "Alavanca isométrica neutra", "Não é classificação biomecânica.", false)
                ));
        seedDiscursive(professor, biomecanica, "Cinemática Articular",
                "Diferença entre Cadeia Cinética Aberta e Fechada",
                "Diferencie exercícios em **Cadeia Cinética Aberta (CCA)** e **Cadeia Cinética Fechada (CCF)**, citando um exemplo prático para membros inferiores e o comportamento do cisalhamento tibial anterior.",
                QuestionDifficulty.MEDIUM, BloomLevel.ANALYZE,
                "Na CCA o segmento distal move-se livremente (ex: cadeira extensora), gerando maior cisalhamento anterior na extensão terminal; na CCF o segmento distal permanece fixo (ex: agachamento), promovendo co-contração isquiotibiais/quadríceps e maior compressão articular estabilizadora.",
                "40% definição correta; 30% exemplos adequados; 30% análise biomecânica do cisalhamento.");

        seedMcq(professor, fisioOrtopedica, "Avaliação Ortopédica",
                "Teste de Lachman na Avaliação do Joelho",
                "O **teste de Lachman** é considerado o exame clínico padrão-ouro para avaliar a integridade de qual estrutura ligamentar do joelho?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Ligamento Cruzado Anterior (LCA)", "Lachman avalia translação anterior da tíbia a 20–30° de flexão.", true),
                        alt("B", "Ligamento Cruzado Posterior (LCP)", "Avaliado pelo teste da gaveta posterior.", false),
                        alt("C", "Ligamento Colateral Medial (LCM)", "Avaliado pelo estresse em valgo.", false),
                        alt("D", "Ligamento Colateral Lateral (LCL)", "Avaliado pelo estresse em varo.", false),
                        alt("E", "Tendão patelar", "Não é avaliado por Lachman.", false)
                ));
        seedMcq(professor, fisioOrtopedica, "Reabilitação Pós-Operatória",
                "Fase Aguda da Entorse Lateral de Tornozelo",
                "Na abordagem fisioterapêutica imediata de uma entorse lateral aguda de tornozelo grau II, qual conduta está alinhada às diretrizes atuais (PEACE & LOVE)?",
                QuestionDifficulty.MEDIUM, BloomLevel.APPLY,
                List.of(
                        alt("A", "Imobilização rígida absoluta por 6 semanas sem carga.", "Retarda remodelamento tecidual.", false),
                        alt("B", "Proteção inicial, elevação, compressão e carga progressiva precoce conforme tolerância.", "Conduta baseada em evidência atual.", true),
                        alt("C", "Calor profundo imediato nas primeiras 12 horas.", "Aumenta edema na fase inflamatória aguda.", false),
                        alt("D", "Alongamento máximo forçado em inversão no 1º dia.", "Estressa o ligamento talofibular anterior lesionado.", false),
                        alt("E", "Retorno imediato a saltos pliométricos.", "Alto risco de relesão.", false)
                ));

        seedMcq(professor, fisiologia, "Fisiologia Cardiovascular",
                "Lei de Frank-Starling do Coração",
                "De acordo com o **mecanismo de Frank-Starling**, o aumento do retorno venoso ao ventrículo esquerdo promove diretamente:",
                QuestionDifficulty.MEDIUM, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "Maior estiramento das fibras miocárdicas e consequente aumento da força de contração e do volume sistólico.", "Princípio central de Frank-Starling.", true),
                        alt("B", "Redução imediata do débito cardíaco por bloqueio nodal.", "Incorreto.", false),
                        alt("C", "Fechamento permanente das valvas semilunares.", "Incorreto.", false),
                        alt("D", "Queda da pré-carga ventricular.", "Retorno venoso aumenta a pré-carga.", false),
                        alt("E", "Aumento exclusivo da frequência cardíaca sem alterar volume sistólico.", "Frank-Starling atua no volume sistólico.", false)
                ));
        seedDiscursive(professor, fisiologia, "Fisiologia Renal",
                "Sistema Renina-Angiotensina-Aldosterona (SRAA)",
                "Descreva a cascata fisiológica do **SRAA** em resposta à queda da pressão de perfusão renal e explique seus efeitos na volemia e na resistência vascular periférica.",
                QuestionDifficulty.HARD, BloomLevel.ANALYZE,
                "Células justaglomerulares liberam renina, que converte angiotensinogênio em angiotensina I; a ECA converte em angiotensina II, promovendo vasoconstrição arteriolar (aumentando RVP) e estímulo à secreção de aldosterona (reabsorção de Na+ e água, elevando a volemia).",
                "40% sequência enzimática correta; 30% ação vasoconstritora; 30% ação da aldosterona na volemia.");

        seedMcq(professor, farmacologia, "Farmacocinética",
                "Efeito de Primeira Passagem Hepática",
                "O **metabolismo de primeira passagem** reduz significativamente a biodisponibilidade de fármacos administrados preferencialmente por qual via?",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Via intravenosa", "Bypass completo do trato GI e fígado.", false),
                        alt("B", "Via oral", "Absorvido pelo trato GI e drenado pela veia porta ao fígado.", true),
                        alt("C", "Via sublingual", "Drenagem direta para a veia cava superior.", false),
                        alt("D", "Via intramuscular", "Absorção direta para circulação sistêmica.", false),
                        alt("E", "Via transdérmica", "Evita primeira passagem hepática.", false)
                ));
        seedMcq(professor, farmacologia, "Farmacodinâmica",
                "Antagonismo Competitivo Reversível",
                "Na presença de um **antagonista competitivo reversível**, como se comporta a curva dose-resposta de um agonista pleno?",
                QuestionDifficulty.HARD, BloomLevel.ANALYZE,
                List.of(
                        alt("A", "Desloca-se para a direita (aumenta $EC_{50}$), mantendo a eficácia máxima ($E_{max}$) alcançável.", "Característica clássica do antagonismo competitivo reversível.", true),
                        alt("B", "Reduz a eficácia máxima ($E_{max}$) de forma insuperável.", "Característica de antagonismo não competitivo.", false),
                        alt("C", "Desloca-se para a esquerda aumentando a potência do agonista.", "Ocorre com moduladores alostéricos positivos.", false),
                        alt("D", "Elimina completamente qualquer resposta celular.", "Superável com maiores concentrações do agonista.", false),
                        alt("E", "Permanece idêntica em potência e eficácia.", "Incorreto.", false)
                ));

        seedMcq(professor, dirConstitucional, "Direitos Fundamentais",
                "Cláusulas Pétreas na Constituição de 1988",
                "Nos termos do **art. 60, § 4º da Constituição Federal de 1988**, NÃO será objeto de deliberação a proposta de emenda tendente a abolir:",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "A forma federativa de Estado, o voto direto/secreto/universal/periódico, a separação dos Poderes e os direitos e garantias individuais.", "Rol exato do art. 60, § 4º da CF/88.", true),
                        alt("B", "O sistema tributário municipal e as alíquotas de IPTU.", "Não é cláusula pétrea.", false),
                        alt("C", "O regime jurídico único dos servidores comissionados.", "Não é cláusula pétrea.", false),
                        alt("D", "O número de ministérios do Poder Executivo.", "Não é cláusula pétrea.", false),
                        alt("E", "A composição do orçamento anual da União.", "Não é cláusula pétrea.", false)
                ));
        seedDiscursive(professor, dirConstitucional, "Controle de Constitucionalidade",
                "Controle Difuso vs. Controle Concentrado",
                "Diferencie o **controle difuso** do **controle concentrado** de constitucionalidade no ordenamento jurídico brasileiro quanto à legitimidade, competência e efeitos da decisão.",
                QuestionDifficulty.MEDIUM, BloomLevel.ANALYZE,
                "No controle difuso qualquer juiz/tribunal analisa incidentalmente no caso concreto com efeito em regra inter partes; no concentrado a competência é do STF (CF) ou TJ (CE) por via principal (ADI/ADC/ADPF), com legitimados do art. 103 e efeitos erga omnes e vinculantes.",
                "40% competência e via; 30% legitimidade; 30% efeitos das decisões.");

        seedMcq(professor, dirCivil, "Responsabilidade Civil",
                "Responsabilidade Civil Objetiva",
                "Segundo o **art. 927, parágrafo único, do Código Civil**, haverá obrigação de reparar o dano independentemente de culpa quando:",
                QuestionDifficulty.MEDIUM, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "Nos casos especificados em lei ou quando a atividade normalmente desenvolvida implicar, por sua natureza, risco para os direitos de outrem.", "Texto exato do parágrafo único do art. 927 do CC.", true),
                        alt("B", "Apenas quando houver condenação penal transitada em julgado.", "Esferas são independentes.", false),
                        alt("C", "Somente em contratos celebrados por escritura pública.", "Incorreto.", false),
                        alt("D", "Exclusivamente quando o autor do dano for menor de idade.", "Incorreto.", false),
                        alt("E", "Nunca, pois o Código Civil adota exclusivamente responsabilidade subjetiva.", "Adota subjetiva como regra e objetiva nas hipóteses legais/risco.", false)
                ));
        seedMcq(professor, dirCivil, "Negócio Jurídico",
                "Plano de Validade do Negócio Jurídico",
                "Conforme o **art. 104 do Código Civil**, a validade do negócio jurídico requer:",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Agente capaz; objeto lícito, possível, determinado ou determinável; forma prescrita ou não defesa em lei.", "Requisitos exatos do art. 104 do CC.", true),
                        alt("B", "Registro obrigatório em cartório de imóveis para qualquer contrato.", "Incorreto.", false),
                        alt("C", "Presença de duas testemunhas em toda manifestação de vontade.", "Não é requisito geral.", false),
                        alt("D", "Homologação judicial prévia.", "Não é requisito geral.", false),
                        alt("E", "Pagamento antecipado integral.", "Incorreto.", false)
                ));

        seedMcq(professor, dirPenal, "Teoria do Delito",
                "Conceito Analítico Tripartido de Crime",
                "Pela corrente **tripartida** majoritária na doutrina penal brasileira, crime é definido como fato:",
                QuestionDifficulty.EASY, BloomLevel.REMEMBER,
                List.of(
                        alt("A", "Típico, ilícito (antijurídico) e culpável.", "Definição clássica tripartida.", true),
                        alt("B", "Apenas típico e punível.", "Omite ilicitude e culpabilidade.", false),
                        alt("C", "Ilícito, culposo e imprescritível.", "Incorreto.", false),
                        alt("D", "Típico e exclusivamente doloso.", "Existem crimes culposos.", false),
                        alt("E", "Meramente imoral e reprovável.", "Direito Penal exige tipicidade estrita.", false)
                ));
        seedMcq(professor, dirPenal, "Excludentes de Ilicitude",
                "Requisitos da Legítima Defesa",
                "De acordo com o **art. 25 do Código Penal**, entende-se em legítima defesa quem, usando moderadamente dos meios necessários, repele:",
                QuestionDifficulty.MEDIUM, BloomLevel.UNDERSTAND,
                List.of(
                        alt("A", "Injusta agressão, atual ou iminente, a direito seu ou de outrem.", "Redação exata do art. 25 do CP.", true),
                        alt("B", "Agressão já cessada com intenção de retaliação posterior.", "Configura vingança, não legítima defesa.", false),
                        alt("C", "Qualquer ofensa futura e incerta.", "Exige atualidade ou iminência.", false),
                        alt("D", "Ordem judicial legalmente expedida.", "Não constitui agressão injusta.", false),
                        alt("E", "Perigo natural sem conduta humana.", "Caracteriza estado de necessidade.", false)
                ));
    }

    private Course saveCourse(String name, String description) {
        return courseRepository.save(Course.builder()
                .name(name)
                .description(description)
                .classFormat(ClassFormat.PRESENCIAL)
                .build());
    }

    private Subject saveSubject(String name, int workload, Shift shift, String description) {
        return subjectRepository.save(Subject.builder()
                .name(name)
                .workload(workload)
                .shift(shift)
                .description(description)
                .build());
    }

    private void linkCourseSubject(Course course, Subject subject) {
        courseSubjectRepository.save(CourseSubject.builder()
                .course(course)
                .subject(subject)
                .build());
    }

    private Subtopic getOrCreateSubtopic(String name) {
        return subtopicRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> subtopicRepository.save(Subtopic.builder().name(name).build()));
    }

    private void seedMcq(
            User author,
            Subject subject,
            String subtopicName,
            String title,
            String stem,
            QuestionDifficulty difficulty,
            BloomLevel bloom,
            List<AltSeed> alts) {
        Subtopic sub = getOrCreateSubtopic(subtopicName);
        Question q = questionRepository.save(Question.builder()
                .author(author)
                .subject(subject)
                .title(title)
                .enunciation(stem)
                .questionType(QuestionType.MULTI_CHOICE)
                .questionStatus(QuestionStatus.AWAIT_REVISION)
                .questionDifficulty(difficulty)
                .bloomLevel(bloom)
                .subtopics(new HashSet<>(List.of(sub)))
                .build());

        int order = 0;
        for (AltSeed a : alts) {
            alternativeRepository.save(QuestionAlternative.builder()
                    .question(q)
                    .label(a.label())
                    .content(a.content())
                    .rationale(a.rationale())
                    .contentType(QuestionContentType.PARAGRAPH)
                    .correct(a.correct())
                    .displayOrder(order++)
                    .build());
        }
    }

    private void seedDiscursive(
            User author,
            Subject subject,
            String subtopicName,
            String title,
            String stem,
            QuestionDifficulty difficulty,
            BloomLevel bloom,
            String expectedSolution,
            String gradingRubric) {
        Subtopic sub = getOrCreateSubtopic(subtopicName);
        questionRepository.save(Question.builder()
                .author(author)
                .subject(subject)
                .title(title)
                .enunciation(stem)
                .questionType(QuestionType.PARAGRAPH)
                .questionStatus(QuestionStatus.AWAIT_REVISION)
                .questionDifficulty(difficulty)
                .bloomLevel(bloom)
                .expectedSolution(expectedSolution)
                .gradingRubric(gradingRubric)
                .subtopics(new HashSet<>(List.of(sub)))
                .build());
    }

    private AltSeed alt(String label, String content, String rationale, boolean correct) {
        return new AltSeed(label, content, rationale, correct);
    }

    private record AltSeed(String label, String content, String rationale, boolean correct) {
    }
}
