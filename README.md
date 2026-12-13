# TP 4 de El Mahi Aya - Application Web avec RAG

Application Web (Jakarta EE 11, JSF + PrimeFaces, Payara 7) du TP 2, modifiée pour faire du RAG avec LangChain4j et Gemini.

## RAG

- 2 fichiers PDF : `rag.pdf` (support de cours sur le fine-tuning et le RAG) et `ml.pdf` (support de cours sur le machine learning).
  L'ingestion est faite une seule fois, au démarrage de l'application (`MagasinEmbeddings`, portée application), dans 2 magasins d'embeddings en mémoire.
- Fonctionnalités des tests du TP 4 utilisées (dans `LlmClient`) :
  - **Routage** (test 3) : un `LanguageModelQueryRouter` choisit le support de cours d'après la description de leur contenu.
  - **Pas de RAG** (test 4) : `QueryRouterPourEviterRag` demande au LM (avec un `PromptTemplate`) si la question porte sur l'IA ; si ce n'est pas le cas (par exemple "Bonjour"), il n'y a pas de RAG.
  - **Transformation de la question** (test 2) : un `CompressingQueryTransformer` reformule la question en tenant compte de la conversation.
- Les décisions (pas de RAG, support de cours choisi) sont écrites dans les logs de Payara (`server.log`).

## Configuration

- Clé de l'API de Gemini dans la variable d'environnement `GEMINI_KEY` (visible par Payara).
- Copier `rag.pdf` et `ml.pdf` dans `src/main/resources` (ils ne sont pas publiés dans ce dépôt).
- Le modèle d'embeddings a besoin de plus de mémoire que la valeur par défaut de Payara : `-Xmx2g` au lieu de `-Xmx512m`
  (console d'administration > Configurations > server-config > JVM Settings > JVM Options, ou `asadmin delete-jvm-options -- -Xmx512m` puis `asadmin create-jvm-options -- -Xmx2g`).
- Le modèle d'embeddings utilise une bibliothèque native qui ne peut être chargée qu'une seule fois : pour redéployer l'application, il faut redémarrer Payara.
