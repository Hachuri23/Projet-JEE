# Guide de démarrage et préparation à la soutenance

## 1. Environnement

Le projet utilise :
- Java 17 ;
- Maven 3.9 ou supérieur ;
- Spring Boot 3.4.5.

Docker n'est pas nécessaire pour lancer les deux services actuels. Il sera nécessaire lorsque Kafka et les conteneurs applicatifs seront intégrés.

## 2. Récupérer le projet

Cloner la branche de travail :

```powershell
git clone https://github.com/Hachuri23/Projet-JEE.git
cd Projet-JEE
```

Vérifier les versions :

```powershell
java -version
mvn -version
```

Compiler et exécuter les tests :

```powershell
mvn clean verify
```

## 3. Démarrer les services

Pour démarrer l'ensemble de l'environnement (Eureka, Kafka, superviseur, deux instances du philosophe et moniteur), utiliser Docker Compose depuis la racine :

```powershell
docker compose up --build
```

Pour un lancement Maven manuel, démarrer dans des terminaux séparés :

```powershell
mvn -pl discovery-service spring-boot:run
mvn -pl supervisor-service spring-boot:run
mvn -pl philosopher-service spring-boot:run
mvn -pl monitor-service spring-boot:run
```

Le lancement manuel du moniteur nécessite Kafka disponible sur localhost:9092. Le superviseur écoute sur le port 8081, le philosophe sur 8080, le moniteur sur 8082 et Eureka sur 8761.

## 4. Tester la réservation des fourchettes

### 4.1 Réserver deux fourchettes

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/eat?firstFork=1&secondFork=2"
```

Le service philosophe transmet la demande au superviseur. Si les deux fourchettes sont libres, le superviseur les attribue au philosophe 1.

### 4.2 Vérifier l'état des réservations

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/supervisor/forks"
```

Les identifiants des fourchettes sont associés aux identifiants des philosophes qui les détiennent.

### 4.3 Vérifier le refus d'une réservation incompatible

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/2/eat?firstFork=2&secondFork=3"
```

La requête doit être refusée, car la fourchette 2 est déjà réservée.

### 4.4 Libérer les fourchettes

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/finish?firstFork=1&secondFork=2"
```

Vérifier ensuite l'état avec l'endpoint `/api/supervisor/forks`.

### 4.5 Vérifier que seul le propriétaire peut libérer les ressources

Réserver les fourchettes 1 et 2 au philosophe 1, puis tenter de les libérer au nom du philosophe 2. Le superviseur doit refuser cette opération.

## 5. Tester l'exclusion mutuelle

Lancer les tests :

```powershell
mvn -pl supervisor-service test
```

Le test `ForkManagerConcurrencyTest` démarre 30 demandes simultanées portant sur les mêmes deux fourchettes. Une seule réservation doit être accordée.

Ce test vérifie un scénario concurrent précis. Il ne prouve pas mathématiquement l'absence de toute anomalie pour toutes les exécutions possibles.

## 6. Tester la résilience

1. Démarrer les deux services.
2. Arrêter le superviseur avec Ctrl+C dans son terminal.
3. Depuis un autre terminal, appeler :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/3/eat?firstFork=3&secondFork=4"
```

Le service philosophe effectue une nouvelle tentative puis utilise le fallback si le superviseur reste inaccessible. La réponse attendue est HTTP 503 avec un message indiquant que le superviseur est temporairement indisponible.

Redémarrer ensuite le superviseur.

Le projet utilise Retry, Circuit Breaker, fallback et TimeLimiter. Le TimeLimiter limite à trois secondes l'attente de l'appel asynchrone.

## 7. Intégration continue

Le fichier `.github/workflows/maven.yml` définit une vérification automatisée avec Java 17 et la commande :

```powershell
mvn -B clean verify
```

Le résultat effectif de la pipeline doit être vérifié dans l'onglet Actions du dépôt GitHub. Ne pas annoncer une pipeline réussie tant qu'un run vert n'est pas visible.

---

# Préparation à la soutenance : notions des TPs

Cette fiche reprend les objectifs visibles dans les supports de TP fournis. Les applications aux philosophes sont indiquées séparément des exercices initiaux.

## TP1 — Instances Spring Boot et Docker

### Ce que le TP fait travailler

Le TP demande de créer un microservice Spring Boot exposant `/hello`, avec un paramètre `name` et une valeur par défaut `World`. Il fait ensuite lancer deux instances, d'abord sur le même port, puis sur des ports différents. Enfin, il demande de construire une image Docker et de lancer plusieurs conteneurs en mappant des ports différents.

### À savoir expliquer

- Un microservice est une application ou un service autonome qui expose une fonctionnalité.
- Une instance est une exécution concrète de ce service.
- Deux instances du même programme peuvent fonctionner en parallèle si elles n'essaient pas d'écouter sur le même port de la machine hôte.
- Dans `8081:8080`, le premier port est celui de la machine hôte et le second celui du conteneur.
- Plusieurs conteneurs peuvent écouter sur le même port interne, car ils disposent chacun de leur propre environnement réseau isolé.
- Une image Docker est le modèle utilisé pour créer des conteneurs. Un conteneur est une instance en cours d'exécution de cette image.

### Questions probables

**Pourquoi deux instances sur le port 8080 ne démarrent-elles pas sur la même machine ?**

Parce que le port hôte est déjà occupé par la première instance. Deux processus ne peuvent pas écouter simultanément sur la même adresse et le même port.

**Pourquoi deux conteneurs peuvent-ils utiliser le port interne 8080 ?**

Chaque conteneur possède son propre espace réseau. On peut donc publier le port interne 8080 du premier sur 8080 côté hôte et celui du second sur 8081 côté hôte.

**Que signifie `docker run -p 8081:8080` ?**

Le port 8081 de la machine hôte est redirigé vers le port 8080 du conteneur.

### Lien avec le projet

Le projet comporte deux applications Spring Boot distinctes. La conteneurisation Docker de ces services reste à ajouter.

## TP2 — Communication REST entre microservices

### Ce que le TP fait travailler

Le TP crée `produit-service` sur le port 8080 avec une route `/produits/{id}`, puis `client-service` sur le port 8081 avec une route `/client/produit/{id}`. Le second service appelle le premier par HTTP, récupère sa réponse et la retourne au client.

### À savoir expliquer

- REST est un style d'architecture pour exposer des ressources via HTTP.
- Une route identifie une opération ou une ressource exposée par le service.
- `@RestController` déclare un contrôleur dont les réponses sont directement sérialisées, notamment en JSON.
- `@GetMapping` associe une méthode à une requête HTTP GET.
- `@PathVariable` récupère une valeur présente dans le chemin de l'URL.
- `RestTemplate` permet à une application Spring d'effectuer un appel HTTP vers un autre service.
- Le service appelant dépend de la disponibilité et du contrat HTTP du service distant.

### Questions probables

**Quelle différence entre un appel direct et un appel via un autre microservice ?**

Dans le TP, le client appelle client-service, qui appelle produit-service. Le second service joue donc le rôle d'intermédiaire et peut enrichir ou transformer la réponse.

**Pourquoi séparer les applications ?**

Chaque service possède son propre rôle, son exécution et son interface. Il peut évoluer et être déployé indépendamment, au prix d'une complexité de communication et de gestion des pannes.

### Lien avec le projet

Le service philosophe appelle le superviseur par HTTP. La séparation des responsabilités reprend le principe du TP.

## TP3 — Kafka et communication événementielle

### Ce que le TP fait travailler

Le TP introduit une communication asynchrone avec Apache Kafka. Le service commandes publie un événement JSON dans le topic `commandes-creees`. Le service clients consomme cet événement, affiche les informations reçues et maintient le nombre de commandes par client. Kafka est lancé avec Docker Compose.

### À savoir expliquer

- Un broker Kafka reçoit, stocke et distribue les événements.
- Un topic est une catégorie de messages dans laquelle les producteurs publient.
- Un producteur envoie un événement à un topic.
- Un consommateur lit les événements d'un topic.
- La communication est asynchrone : le producteur n'a pas besoin d'attendre que le consommateur traite le message.
- Un événement décrit quelque chose qui s'est produit, par exemple la création d'une commande.
- Kafka réduit le couplage temporel entre producteurs et consommateurs, mais implique de gérer les erreurs, les doublons éventuels et l'ordre des messages selon la configuration.

### Questions probables

**Quelle différence entre REST et Kafka ?**

REST correspond généralement à une requête/réponse directe : l'appelant attend une réponse. Kafka transmet des événements via un broker ; le producteur et le consommateur peuvent fonctionner indépendamment.

**Qu'est-ce qu'un topic ?**

Un flux logique nommé dans lequel les producteurs écrivent et depuis lequel les consommateurs lisent.

**Pourquoi utiliser Kafka pour le moniteur des philosophes ?**

Chaque philosophe pourrait publier ses changements d'état. Le moniteur consommerait ces événements sans que les philosophes aient à appeler directement le moniteur.

### Lien avec le projet

Le service philosophe publie les événements START_EATING et FINISH_EATING dans le topic philosopher-events. Le monitor-service les consomme et expose le dernier état observé de chaque philosophe sur /api/monitor/philosophers.

## TP4 — Enregistrement et découverte de services

### Ce que le support fourni demande

Le document TP4 fourni demande de reproduire et comprendre le guide Spring consacré à l'enregistrement et à la découverte de services.

### À savoir expliquer

- Un registre de services conserve les informations sur les services disponibles.
- Un service s'enregistre auprès du registre au démarrage.
- Un client peut rechercher un service par son nom logique plutôt que de connaître directement son adresse.
- La découverte évite de coder en dur toutes les adresses des instances.
- Le registre facilite les changements d'adresses et la présence de plusieurs instances.

### Question probable

**Quel problème résout la découverte de services ?**

Dans une architecture distribuée, les adresses et le nombre d'instances peuvent changer. Le registre permet de retrouver dynamiquement un service disponible.

### Limite de cette fiche

Le PDF TP4 fourni renvoie au guide Spring et ne détaille pas d'autres exercices dans le document. Il faut donc s'appuyer sur le guide effectivement reproduit en TP pour les détails de configuration.

### Lien avec le projet

La découverte de services n'est pas encore intégrée. Le projet utilise actuellement une URL de superviseur configurée dans `application.yml`.

## TP5 — Résilience des microservices avec Resilience4j

### Ce que le TP fait travailler

Le TP construit deux services : service-commande sur le port 8080 et service-client sur le port 8081. Le premier appelle le second. Le TP provoque ensuite l'arrêt du service Client et étudie plusieurs protections : fallback, Circuit Breaker, Retry et Timeout/TimeLimiter, puis leur combinaison.

### À savoir expliquer

- Une panne distante peut empêcher le service appelant de répondre correctement.
- Le fallback fournit une réponse de repli lorsque l'appel distant échoue.
- Retry répète un appel après certains échecs. Il est utile pour des erreurs temporaires, mais peut augmenter la charge si on l'utilise sans limite.
- Circuit Breaker surveille les échecs. Il peut ouvrir le circuit pour éviter de continuer à appeler un service qui échoue, puis autoriser des essais après une période d'attente.
- TimeLimiter impose une durée maximale à une opération asynchrone.
- Ces mécanismes ont des rôles différents et peuvent être combinés.

### Questions probables

**Quelle différence entre Retry et Circuit Breaker ?**

Retry réessaie une opération. Circuit Breaker arrête temporairement les appels lorsque le taux d'échec devient trop élevé.

**Pourquoi ne pas faire Retry indéfiniment ?**

Cela peut ralentir les réponses, saturer le service distant et amplifier une panne.

**À quoi sert le fallback ?**

À fournir une réponse alternative contrôlée lorsque l'appel distant ne peut pas aboutir.

**À quoi sert le TimeLimiter ?**

À éviter qu'une opération asynchrone reste en attente trop longtemps.

### Lien avec le projet

Le service philosophe utilise Retry, Circuit Breaker et fallback pour ses appels au superviseur. Le TimeLimiter n'est pas encore intégré. Le test manuel d'indisponibilité est décrit dans la partie démarrage.

---

## Notions transversales du projet à maîtriser

- **Section critique :** portion du code qui manipule une ressource partagée.
- **Exclusion mutuelle :** empêcher plusieurs exécutions d'accéder simultanément à la même ressource de façon incompatible.
- **synchronized :** mécanisme Java qui protège l'exécution d'une méthode ou d'un bloc par un verrou associé à l'objet.
- **Interblocage :** plusieurs processus attendent indéfiniment des ressources détenues les uns par les autres.
- **Famine :** un processus reste privé d'une ressource alors que d'autres continuent à progresser.
- **Protocole par jetons :** le droit d'utiliser une ressource est représenté par un jeton unique qui circule entre les processus.
- **ZooKeeper :** outil de coordination distribuée pouvant servir à implémenter des verrous distribués.

## Ce qu'il ne faut pas prétendre à la soutenance

- Le protocole distribué par jetons n'est pas implémenté.
- ZooKeeper n'est pas intégré.
- Kubernetes et les déploiements automatisés ne sont pas intégrés.
- Les tests d'intégration Kafka avec un broker réel restent à exécuter.
- Les tests actuels ne constituent pas une preuve formelle de correction.

Présenter précisément ce qui fonctionne et ce qui reste à faire est préférable à revendiquer des fonctionnalités qui ne sont pas présentes.
