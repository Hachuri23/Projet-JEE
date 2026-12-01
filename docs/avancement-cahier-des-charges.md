# Correspondance entre le cahier des charges, les TPs et le projet

Ce document distingue les notions étudiées en TP, leur intégration dans le dépôt et les exigences plus larges du projet. Une configuration ajoutée n'est considérée comme validée qu'après exécution des tests correspondants.

## Bilan des TPs

| TP | Notion travaillée | Intégration dans le dépôt | Validation connue |
| --- | --- | --- | --- |
| TP1 | Instances Spring Boot et Docker | Dockerfile commun et Docker Compose ajoutés ; deux instances du service philosophe sont définies | Build Docker à exécuter |
| TP2 | Communication REST entre microservices | Philosophe appelle le superviseur en HTTP ; réservation et libération exposées | CI Maven déjà verte avant cette évolution ; nouvelle compilation à confirmer |
| TP3 | Kafka, producteurs et consommateurs | Événements de début/fin de repas publiés par le philosophe ; moniteur consommateur et endpoints REST | Tests unitaires du moniteur ajoutés ; intégration avec broker réel à exécuter |
| TP4 | Enregistrement et découverte de services | Serveur Eureka et clients Eureka ; le philosophe recherche le superviseur dans le registre | Vérification via l'interface Eureka à effectuer |
| TP5 | Fallback, Retry, Circuit Breaker et TimeLimiter | Retry, Circuit Breaker, fallback et TimeLimiter configurés sur les appels asynchrones au superviseur | Scénario de timeout à valider en exécution |

## Section 1 — Philosophes gâtés

### Exigences du projet
- Déployer plusieurs microservices philosophes indépendants.
- Faire remonter leurs événements vers un moniteur.
- Utiliser une communication événementielle pour suivre l'activité des philosophes.

### Déjà étudié dans les TPs
- TP1 : bases de l'architecture microservices et de l'environnement Docker.
- TP3 : échange de messages avec Apache Kafka, notamment la publication et la consommation d'événements.

### Réalisation dans le dépôt
- Le service philosophe publie un événement JSON `START_EATING` après une réservation acceptée.
- Il publie un événement JSON `FINISH_EATING` après une libération acceptée.
- Les événements contiennent l'identifiant du philosophe, le type d'événement, les identifiants des fourchettes et un horodatage.
- Le topic utilisé est `philosopher-events`.
- Le service `monitor-service` consomme les événements et expose le dernier état connu de chaque philosophe.
- Docker Compose démarre deux instances du service philosophe.

### État
Socle producteur/consommateur et moniteur ajouté. Le test unitaire vérifie le traitement d'événements par le moniteur. Un test d'intégration avec un broker Kafka réel, les scénarios de redémarrage et la persistance durable de l'état restent à compléter.

## Section 2 — Philosophes avec superviseur

### Exigences du projet
- Chaque philosophe interroge le superviseur lorsqu'il souhaite obtenir une fourchette.
- Le superviseur attribue une fourchette si elle est disponible et accepte sa libération.
- Commencer par une version simple et identifier ses limites à l'aide de tests.

### Déjà étudié dans les TPs
- TP2 : création de microservices Spring Boot indépendants et communication HTTP entre services.

### Réalisation dans le dépôt
- Le superviseur expose les opérations de réservation et de libération.
- Le service philosophe appelle le superviseur par HTTP.
- Le superviseur réserve les deux fourchettes dans une opération atomique.

### État
Communication REST et réservation atomique présentes. La version naïve demandée pour l'étude comparative — réservation fourchette par fourchette et démonstration de ses limites — reste à ajouter si elle est exigée dans le rendu du projet.

## Section 3 — Section critique et exclusion mutuelle

### Exigences du projet
- Prendre en compte le traitement simultané de requêtes par plusieurs threads.
- Protéger l'état partagé des fourchettes.
- Vérifier que les deux fourchettes sont libres avant de les réserver ensemble.

### Déjà étudié dans les TPs
- TP2 : accès concurrents aux services et synchronisation ; les notions de section critique et de verrou sont à approfondir dans le projet.

### Réalisation dans le dépôt
- La réservation centrale des deux fourchettes est protégée par une méthode synchronisée dans le superviseur.
- Les tests unitaires couvrent l'attribution, le refus d'une ressource occupée et la libération par son propriétaire.
- Un test de concurrence lance 30 demandes simultanées sur les mêmes fourchettes et vérifie qu'un seul philosophe obtient la réservation.

### État
Socle d'exclusion mutuelle présent et testé sur le scénario concurrent décrit. Le test ne prouve pas formellement toutes les exécutions possibles. Une comparaison automatisée avec et sans verrou reste à ajouter si elle est explicitement demandée.

## Section 3.3 — Protocole distribué par jetons

### Exigences du projet
- Chaque philosophe est un microservice Spring Boot et communique avec les autres par HTTP.
- Il n'existe aucun superviseur central pour attribuer les fourchettes.
- Chaque fourchette possède un jeton unique représentant le droit exclusif de l'utiliser.
- Diffuser et mémoriser les demandes horodatées, gérer les demandes simultanées, les retransmissions, l'équité, les interblocages et la famine.

### Déjà étudié dans les TPs
- TP2 : communication HTTP entre microservices.
- Les TPs fournissent les bases de communication ; ils ne réalisent pas le protocole distribué spécifique demandé ici.

### État
Non implémenté. Cette partie constitue une variante distincte de l'architecture avec superviseur et reste hors du périmètre des seuls compléments techniques TP1 à TP5.

## Section 4 — Tests

### Exigences du projet
- Tests unitaires avec JUnit 5 et Mockito.
- Tests d'intégration entre plusieurs philosophes.
- Tests de concurrence sur les demandes simultanées.
- Tests de résilience avec délais, indisponibilités et interruptions de communication.
- Analyse des propriétés vérifiées et des limites des tests.

### Déjà étudié dans les TPs
- TP5 : fallback, Retry, Circuit Breaker et TimeLimiter avec Resilience4j pour gérer les défaillances d'un service distant.
- JUnit et les tests Spring Boot constituent la base de validation des composants.

### Réalisation dans le dépôt
- Tests unitaires du gestionnaire de fourchettes et test de concurrence présents.
- Tests unitaires du moniteur ajoutés pour vérifier les états `EATING` et `THINKING`.
- Le service philosophe utilise Retry, Circuit Breaker et fallback.
- Le TimeLimiter est configuré sur les opérations asynchrones, avec une limite de trois secondes.

### État
Les tests unitaires existants sont présents. Les tests d'intégration multi-services, l'intégration Kafka avec broker réel et les scénarios automatisés de timeout/panne restent à exécuter ou à compléter.

## Section 6 — Approche DevOps

### Exigences du projet
- Conteneuriser les services avec Docker.
- Utiliser Kafka pour les événements.
- Préparer le déploiement Kubernetes.
- Mettre en place une chaîne CI/CD.

### Déjà étudié dans les TPs
- TP1 : premières manipulations de conteneurs Docker.
- TP3 : producteurs, consommateurs et échanges via Kafka.

### Réalisation dans le dépôt
- Dockerfile multi-stage pour construire les quatre microservices.
- Fichier Docker Compose pour Kafka, Eureka, le superviseur, deux instances du philosophe et le moniteur.
- Pipeline GitHub Actions exécutant `mvn clean verify` avec Java 17 sur push et pull request.

### État
Les fichiers Docker et Compose ainsi que l'intégration Kafka sont ajoutés. Le build des images et le démarrage de l'ensemble doivent être vérifiés sur une machine disposant de Docker. Kubernetes et le déploiement automatisé des images ne sont pas intégrés.

## TP4 — Découverte de services

Le document TP4 disponible indique la reproduction d'un guide Spring sur l'enregistrement et la découverte de services. Le dépôt utilise Eureka :
- `discovery-service` héberge le registre ;
- le superviseur et le philosophe s'enregistrent comme clients ;
- le philosophe recherche le service logique `supervisor-service` avant son appel HTTP ;
- une URL de secours est conservée pour le lancement local sans registre.

La présence du serveur et des clients dans le code ne remplace pas une vérification d'exécution de l'enregistrement et de la découverte.

## Ordre de validation restant

1. Exécuter `mvn clean verify` à la racine.
2. Exécuter `docker compose up --build` et vérifier que Kafka, Eureka, le superviseur, les deux instances du philosophe et le moniteur démarrent.
3. Vérifier l'enregistrement des services dans Eureka.
4. Réserver puis libérer des fourchettes et consulter les événements dans le moniteur.
5. Arrêter le superviseur et vérifier la réponse de repli ; provoquer un appel lent pour valider spécifiquement le TimeLimiter.
6. Ajouter les tests d'intégration Kafka et multi-services.

## Limites connues

- Le protocole distribué par jetons n'est pas implémenté.
- ZooKeeper n'est pas intégré.
- Kubernetes n'est pas intégré.
- Les tests actuels ne constituent pas une preuve formelle de correction.
- Le moniteur conserve son état en mémoire et ne fournit pas de stockage applicatif durable.
- Les tests d'intégration Kafka et les validations complètes Docker/Eureka/TimeLimiter restent à exécuter.
