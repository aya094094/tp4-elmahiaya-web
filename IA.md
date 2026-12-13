# Utilisation de l'IA - TP4 Application Web

El Mahi Aya



## Utilisation 1 - Mémoire du serveur Payara

### Problème rencontré

Le modèle d'embeddings demande plus de mémoire que celle prévue par la configuration initiale de Payara. Le README du projet indique une configuration de 512 Mo à remplacer par 2 Go.

### Raison de l'utilisation de l'IA

Comprendre quelle option JVM modifier et où vérifier la configuration du serveur.

### Prompt utilisé

> Comment augmenter la mémoire de Payara pour utiliser le modèle d'embeddings ? Je dois modifier le pom.xml ou la configuration du serveur ?

### Réponse de l'IA

Il faut modifier la configuration JVM de Payara et non le fichier `pom.xml`. L'option `-Xmx` indique la taille maximale du tas Java.

Dans la console d'administration de Payara, aller dans `Configurations`, puis `server-config`, `JVM Settings` et `JVM Options`. Remplacer `-Xmx512m` par `-Xmx2g`.

Il faut redémarrer le serveur pour appliquer la modification et consulter `server.log` si le problème persiste. Augmenter le tas ne règle pas nécessairement les problèmes de mémoire native.

### Ce que j'ai appris

Les dépendances Maven et la mémoire du serveur sont deux choses différentes. Le fichier `pom.xml` sert à gérer les dépendances du projet, alors que la mémoire disponible pour la JVM se configure dans Payara.

## Utilisation 2 - Initialisation des PDF et mémoire de conversation

### Problème rencontré

En passant des tests Java à l'application Web, il faut décider où initialiser les deux magasins d'embeddings et éviter de partager l'historique de conversation entre les utilisateurs.

### Raison de l'utilisation de l'IA

Comprendre quelle portée utiliser pour les ressources de l'application Jakarta EE.

### Prompt utilisé

> Dans mon application JSF, est-ce que je dois mettre le magasin d'embeddings et la mémoire du chatbot dans la même classe ApplicationScoped ?

### Réponse de l'IA

Le magasin d'embeddings peut être dans une classe `@ApplicationScoped`, car les deux PDF sont communs à tous les utilisateurs. Une méthode `@PostConstruct` permet de faire leur ingestion lors de l'initialisation de cette classe.

En revanche, il ne faut pas partager une seule mémoire de conversation entre tous les utilisateurs. Elle doit être propre à chaque conversation, par exemple avec une instance d'assistant par session, ou une mémoire identifiée par conversation.

Une classe à portée application n'est pas nécessairement initialisée au démarrage du serveur : elle peut être créée à sa première utilisation.

### Ce que j'ai appris

Partage des embeddings des documents se fait sans partage des messages des utilisateurs. Partage des embeddings évite de recalculer les embeddings à chaque question tout en conservant les conversations séparées.
