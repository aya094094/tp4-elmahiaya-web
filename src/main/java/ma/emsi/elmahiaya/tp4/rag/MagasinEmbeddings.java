package ma.emsi.elmahiaya.tp4.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.logging.Logger;

/**
 * Phase 1 du RAG (ingestion) : les 2 fichiers PDF sont découpés en segments, et les embeddings
 * des segments sont enregistrés dans 2 magasins d'embeddings en mémoire (un par fichier).
 * De portée application : l'ingestion n'est faite qu'une seule fois, au démarrage de l'application,
 * et les magasins sont partagés par toutes les conversations.
 */
@ApplicationScoped
public class MagasinEmbeddings {

    private static final Logger LOGGER = Logger.getLogger(MagasinEmbeddings.class.getName());

    private EmbeddingModel embeddingModel;
    /**
     * ContentRetriever pour le support de cours sur le fine-tuning et le RAG.
     */
    private ContentRetriever contentRetrieverRag;
    /**
     * ContentRetriever pour le support de cours sur le machine learning.
     */
    private ContentRetriever contentRetrieverMl;

    @PostConstruct
    void init() {
        this.embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        this.contentRetrieverRag = creerContentRetriever(ingerer("rag.pdf"));
        this.contentRetrieverMl = creerContentRetriever(ingerer("ml.pdf"));
    }

    /**
     * Pour faire l'ingestion dès le démarrage de l'application, et pas à la première question.
     */
    void demarrage(@Observes @Initialized(ApplicationScoped.class) Object event) {
        LOGGER.info("Magasins d'embeddings prêts");
    }

    /**
     * Ingestion d'un fichier PDF placé dans src/main/resources (donc dans le classpath).
     */
    private EmbeddingStore<TextSegment> ingerer(String nomFichier) {
        DocumentParser documentParser = new ApacheTikaDocumentParser();
        Document document;
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(nomFichier)) {
            if (inputStream == null) {
                throw new IllegalStateException("Fichier " + nomFichier + " introuvable dans src/main/resources");
            }
            document = documentParser.parse(inputStream);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        List<TextSegment> segments = DocumentSplitters.recursive(300, 30).split(document);
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();
        EmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();
        embeddingStore.addAll(embeddings, segments);
        LOGGER.info(nomFichier + " : " + segments.size() + " segments enregistrés");
        return embeddingStore;
    }

    private ContentRetriever creerContentRetriever(EmbeddingStore<TextSegment> embeddingStore) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(2)
                .minScore(0.5)
                .build();
    }

    public ContentRetriever getContentRetrieverRag() {
        return contentRetrieverRag;
    }

    public ContentRetriever getContentRetrieverMl() {
        return contentRetrieverMl;
    }
}
