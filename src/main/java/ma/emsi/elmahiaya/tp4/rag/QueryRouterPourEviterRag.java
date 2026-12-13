package ma.emsi.elmahiaya.tp4.rag;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.rag.query.router.QueryRouter;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.logging.Logger;

/**
 * QueryRouter qui laisse le LM décider s'il faut faire du RAG ou pas (test 4 "Pas de RAG").
 * Si la requête ne porte pas sur l'IA (par exemple "Bonjour"), aucun ContentRetriever n'est retourné
 * et il n'y a pas de RAG. Sinon, le choix de la source est délégué à un autre QueryRouter (routage, test 3).
 */
public class QueryRouterPourEviterRag implements QueryRouter {

    private static final Logger LOGGER = Logger.getLogger(QueryRouterPourEviterRag.class.getName());

    private static final PromptTemplate PROMPT_TEMPLATE = PromptTemplate.from(
            "Est-ce que la requête '{{requete}}' porte sur l'intelligence artificielle, "
            + "par exemple sur le machine learning, le fine-tuning ou le RAG (Retrieval Augmented Generation) ? "
            + "Réponds seulement par 'oui', 'non' ou 'peut-être'.");

    private final ChatModel model;
    /**
     * QueryRouter utilisé si la requête porte sur l'IA.
     */
    private final QueryRouter queryRouterSiIa;

    public QueryRouterPourEviterRag(ChatModel model, QueryRouter queryRouterSiIa) {
        this.model = model;
        this.queryRouterSiIa = queryRouterSiIa;
    }

    @Override
    public Collection<ContentRetriever> route(Query query) {
        Prompt prompt = PROMPT_TEMPLATE.apply(Map.of("requete", query.text()));
        String reponse = model.chat(prompt.text());
        LOGGER.info("Requête '" + query.text() + "' porte sur l'IA ? " + reponse);
        if (reponse.toLowerCase().contains("non")) {
            // Pas de RAG
            return Collections.emptyList();
        }
        return queryRouterSiIa.route(query);
    }
}
