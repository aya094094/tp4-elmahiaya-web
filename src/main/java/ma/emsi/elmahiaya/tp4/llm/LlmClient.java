package ma.emsi.elmahiaya.tp4.llm;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.enterprise.context.Dependent;

import java.io.Serializable;

/**
 * Classe "métier" qui travaille avec le LLM (Gemini) en utilisant LangChain4j.
 * De portée Dependent : l'instance sera supprimée quand l'instance du backing bean sera supprimée.
 * Implémente Serializable car le backing bean (de portée view) l'implémente.
 */
@Dependent
public class LlmClient implements Serializable {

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

    public LlmClient() {
        // Récupère la clé secrète de l'API de Gemini dans une variable d'environnement
        String cle = System.getenv("GEMINI_KEY");

        // Modèle de chat qui représente le LLM
        ChatModel model = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.5-flash-lite")
                .build();

        // Mémoire de la conversation
        this.chatMemory = MessageWindowChatMemory.withMaxMessages(20);
        // Création de l'assistant avec AiServices
        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory)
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
