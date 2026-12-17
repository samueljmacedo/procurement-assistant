package dev.samuelmacedo.procurement.procurement_assistant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.ollama.OllamaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest()
@Testcontainers
@ActiveProfiles("test")
class VectorStoreRoundTripTest {

    private static final String ARTIGO_5 = """
            Na aplicação desta Lei, serão observados os princípios da legalidade, da impessoalidade, da moralidade, da publicidade, da eficiência, do interesse público, da probidade administrativa, da igualdade, do planejamento, da transparência, da eficácia, da segregação de funções, da motivação, da vinculação ao edital, do julgamento objetivo, da segurança jurídica, da razoabilidade, da competitividade, da proporcionalidade, da celeridade, da economicidade e do desenvolvimento nacional sustentável, assim como as disposições do Decreto-Lei nº 4.657, de 4 de setembro de 1942 (Lei de Introdução às Normas do Direito Brasileiro).
            """;
    private static final String ARTIGO_28 = """
            São modalidades de licitação:
            I - pregão;
            II - concorrência;
            III - concurso;
            IV - leilão;
            V - diálogo competitivo.
            § 1º Além das modalidades referidas no caput deste artigo, a Administração pode servir-se dos procedimentos auxiliares previstos no art. 78 desta Lei.
            § 2º É vedada a criação de outras modalidades de licitação ou, ainda, a combinação daquelas referidas no caput deste artigo.""";
    private static final String ARTIGO_33 = """
            O julgamento das propostas será realizado de acordo com os seguintes critérios:
            I - menor preço;
            II - maior desconto;
            III - melhor técnica ou conteúdo artístico;
            IV - técnica e preço;
            V - maior lance, no caso de leilão;
            VI - maior retorno econômico.""";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:1.0.0-pg18")
                    .asCompatibleSubstituteFor("postgres"));

    @Container
    @ServiceConnection
    static OllamaContainer ollama = new OllamaContainer("ollama/ollama:0.40.22");

    @Autowired
    VectorStore vectorStore;


    @Test
    void returnsTheMostRelevantArticleFirst() {
        SearchRequest request = SearchRequest.builder()
                .query("Quais as modalidades de licitação?")
                .topK(3)
                .build();
        List<Document> response = vectorStore.similaritySearch(request);
        assertThat(response).hasSize(3);
        assertThat(response.getFirst().getMetadata().get("artigo")).isEqualTo("28");
    }

    @Test
    void returnsTheMostRelevantArticleFirstForAnEnglishQuestion() {
        SearchRequest request = SearchRequest.builder()
                .query("What are the types of procurement?")
                .topK(3)
                .build();
        List<Document> response = vectorStore.similaritySearch(request);
        assertThat(response).hasSize(3);
        assertThat(response.getFirst().getMetadata().get("artigo")).isEqualTo("28");
    }

    @BeforeEach
    void setUp() {
        Document document1 = new Document(
                UUID.nameUUIDFromBytes("lei-14133-art-5".getBytes(StandardCharsets.UTF_8)).toString(),
                ARTIGO_5,
                Map.of("artigo", "5")
        );
        Document document2 = new Document(
                UUID.nameUUIDFromBytes("lei-14133-art-28".getBytes(StandardCharsets.UTF_8)).toString(),
                ARTIGO_28,
                Map.of("artigo", "28")
        );
        Document document3 = new Document(
                UUID.nameUUIDFromBytes("lei-14133-art-33".getBytes(StandardCharsets.UTF_8)).toString(),
                ARTIGO_33,
                Map.of("artigo", "33")
        );

        vectorStore.add(List.of(document1, document2, document3));
    }
}