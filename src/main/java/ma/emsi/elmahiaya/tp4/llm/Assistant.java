package ma.emsi.elmahiaya.tp4.llm;

/**
 * Service IA : interactions de l'application avec le LLM.
 * L'implémentation de cette interface est fournie par LangChain4j (AiServices).
 */
public interface Assistant {
  String chat(String prompt);
}
