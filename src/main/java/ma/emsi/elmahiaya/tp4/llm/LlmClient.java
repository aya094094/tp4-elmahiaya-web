package ma.emsi.elmahiaya.tp4.llm;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;
import dev.langchain4j.rag.query.transformer.QueryTransformer;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import ma.emsi.elmahiaya.tp4.rag.MagasinEmbeddings;
import ma.emsi.elmahiaya.tp4.rag.QueryRouterPourEviterRag;

import java.io.Serializable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Classe "métier" qui travaille avec le LLM (Gemini) en utilisant LangChain4j.
 * Le LLM répond en s'appuyant sur 2 supports de cours (RAG) :
 * - routage : le LM choisit le support de cours à utiliser ;
 * - pas de RAG si la question ne porte pas sur l'IA ;
 * - transformation de la question (CompressingQueryTransformer) pour tenir compte de la conversation.
 * De portée Dependent : l'instance sera supprimée quand l'instance du backing bean sera supprimée.
 * Implémente Serializable car le backing bean (de portée view) l'implémente.
 */
@Dependent
public class LlmClient implements Serializable {

    private static final Logger LOGGER = Logger.getLogger(LlmClient.class.getName());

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

        // Routage : le LM choisit le support de cours d'après la description de leur contenu
        ContentRetriever contentRetrieverRag = magasinEmbeddings.getContentRetrieverRag();
        ContentRetriever contentRetrieverMl = magasinEmbeddings.getContentRetrieverMl();
        Map<ContentRetriever, String> descriptions = new HashMap<>();
        descriptions.put(contentRetrieverRag,
                "Support de cours sur le fine-tuning et le RAG (Retrieval Augmented Generation) : "
                + "embeddings, bases de données vectorielles, découpage des documents, LangChain4j");
        descriptions.put(contentRetrieverMl,
                "Support de cours sur le machine learning : apprentissage supervisé et non supervisé, "
                + "régression, classification, réseaux de neurones, entraînement et évaluation des modèles");
        QueryRouter languageModelQueryRouter = new LanguageModelQueryRouter(model, descriptions);
        // Pour voir dans les logs de Payara le ou les supports de cours choisis par le LM
        Map<ContentRetriever, String> nomsSupports = Map.of(contentRetrieverRag, "rag.pdf", contentRetrieverMl, "ml.pdf");
        QueryRouter queryRouterSupports = query -> {
            Collection<ContentRetriever> contentRetrievers = languageModelQueryRouter.route(query);
            LOGGER.info("Supports de cours choisis pour '" + query.text() + "' : "
                    + contentRetrievers.stream().map(nomsSupports::get).toList());
            return contentRetrievers;
        };

        // Pas de RAG si la question ne porte pas sur l'IA
        QueryRouter queryRouter = new QueryRouterPourEviterRag(model, queryRouterSupports);

        // Transformation de la question pour qu'elle soit compréhensible sans l'historique de la conversation
        QueryTransformer queryTransformer = new CompressingQueryTransformer(model);

        RetrievalAugmentor retrievalAugmentor = DefaultRetrievalAugmentor.builder()
                .queryTransformer(queryTransformer)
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
