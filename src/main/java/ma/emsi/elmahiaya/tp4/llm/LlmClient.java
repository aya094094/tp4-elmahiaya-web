package ma.emsi.elmahiaya.tp4.llm;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.router.DefaultQueryRouter;
import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import ma.emsi.elmahiaya.tp4.rag.MagasinEmbeddings;

import java.io.Serializable;

/**
 * Classe "métier" qui travaille avec le LLM (Gemini) en utilisant LangChain4j.
 * Le LLM répond en s'appuyant sur 2 supports de cours (RAG).
 * De portée Dependent : l'instance sera supprimée quand l'instance du backing bean sera supprimée.
 * Implémente Serializable car le backing bean (de portée view) l'implémente.
 */
@Dependent
public class LlmClient implements Serializable {

    /**
     * Magasins d'embeddings des 2 supports de cours (phase 1 du RAG, faite au démarrage de l'application).
     */
    @Inject
    private MagasinEmbeddings magasinEmbeddings;

    /**
     * Rôle système choisi par l'utilisateur pour l'assistant IA.
     */
    private String systemRole;
    /**
     * Assistant (service IA) dont l'implémentation est fournie par LangChain4j.
     */
    private Assistant assistant;
    /**
     * Mémoire pour garder l'historique de la conversation (l'API du LLM est sans état).
     */
    private ChatMemory chatMemory;

    /**
     * Les champs injectés ne sont pas encore initialisés dans le constructeur,
     * d'où l'utilisation d'une méthode @PostConstruct.
     */
    @PostConstruct
    void init() {
        // Récupère la clé secrète de l'API de Gemini dans une variable d'environnement
        String cle = System.getenv("GEMINI_KEY");

        // Modèle de chat qui représente le LLM (température basse pour le RAG)
        ChatModel model = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.5-flash-lite")
                .temperature(0.3)
                .build();

        // ===== Phase 2 du RAG =====

        // Les 2 supports de cours sont utilisés pour toutes les questions
        ContentRetriever contentRetrieverRag = magasinEmbeddings.getContentRetrieverRag();
        ContentRetriever contentRetrieverMl = magasinEmbeddings.getContentRetrieverMl();
        QueryRouter queryRouter = new DefaultQueryRouter(contentRetrieverRag, contentRetrieverMl);

        RetrievalAugmentor retrievalAugmentor = DefaultRetrievalAugmentor.builder()
                .queryRouter(queryRouter)
                .build();

        // Mémoire de la conversation
        this.chatMemory = MessageWindowChatMemory.withMaxMessages(20);
        // Création de l'assistant avec AiServices
        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory)
                .retrievalAugmentor(retrievalAugmentor)
                .build();
    }

    /**
     * Rôle système : il est ajouté à la mémoire comme SystemMessage pour que le LLM en tienne compte.
     * La mémoire est vidée avant car le contexte change complètement.
     */
    public void setSystemRole(String systemRole) {
        this.systemRole = systemRole;
        this.chatMemory.clear();
        this.chatMemory.add(SystemMessage.from(systemRole));
    }

    /**
     * Envoie une question au LLM et retourne sa réponse.
     */
    public String envoyerQuestion(String question) {
        return this.assistant.chat(question);
    }
}
