# Projet JEE — Philosophes distribués

## 1. Présentation

Ce projet met en œuvre le problème des philosophes mangeurs avec plusieurs microservices Spring Boot. Il rassemble les principales notions travaillées dans les TPs : instances et conteneurs Docker, communication REST, événements Kafka, découverte de services et résilience.

| Service | Port | Rôle |
| --- | ---: | --- |
| `discovery-service` | 8761 | Registre Eureka pour la découverte des services |
| `supervisor-service` | 8081 | Réservation et libération atomiques des fourchettes |
| `philosopher-service` | 8080 | API d'un philosophe, appels au superviseur et publication d'événements |
| `monitor-service` | 8082 | Consommation des événements Kafka et suivi de l'état des philosophes |

Kafka écoute sur le port 9092. Le projet reste organisé en modules Maven indépendants.

## 2. Prérequis

Pour le lancement local :
- Java 17 ;
- Maven 3.9 ou supérieur.

Pour le lancement complet avec Docker :
- Docker Desktop avec Docker Compose.

Vérification sous PowerShell :

```powershell
java -version
mvn -version
docker --version
docker compose version
```

## 3. Démarrage complet avec Docker Compose

Depuis la racine du dépôt, lancez :

```powershell
docker compose up --build
```

Compose construit les images des quatre microservices et démarre Kafka. Il lance deux instances du service philosophe, publiées sur les ports 8080 et 8083, pour illustrer l'exécution de plusieurs instances d'une même application.

Interfaces utiles :
- Eureka : [http://localhost:8761](http://localhost:8761)
- Superviseur : [http://localhost:8081](http://localhost:8081)
- Philosophe, instance 1 : [http://localhost:8080](http://localhost:8080)
- Philosophe, instance 2 : [http://localhost:8083](http://localhost:8083)
- Moniteur : [http://localhost:8082](http://localhost:8082)

Pour arrêter les conteneurs :

```powershell
docker compose down
```

Pour supprimer également les données Kafka conservées dans les volumes éventuels, utilisez `docker compose down -v`.

## 4. Démarrage local avec Maven

Le lancement Maven permet de démarrer les services sans conteneuriser les applications. Pour bénéficier de la découverte de services, démarrez Eureka dans un premier terminal :

```powershell
mvn -pl discovery-service spring-boot:run
```

Puis démarrez le superviseur :

```powershell
mvn -pl supervisor-service spring-boot:run
```

Démarrez ensuite le service philosophe :

```powershell
mvn -pl philosopher-service spring-boot:run
```

Enfin, si Kafka est disponible sur `localhost:9092`, démarrez le moniteur :

```powershell
mvn -pl monitor-service spring-boot:run
```

Sans Eureka, le service philosophe conserve l'URL de secours `http://localhost:8081`. Sans Kafka, les réservations REST restent utilisables, mais les événements ne peuvent pas être consommés par le moniteur. Pour tester l'ensemble des TPs, préférez Docker Compose.

## 5. Tester les réservations REST (TP2)

Demander les fourchettes 1 et 2 au nom du philosophe 1 :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/eat?firstFork=1&secondFork=2"
```

Un deuxième philosophe ne peut pas réserver la fourchette 2 tant qu'elle est détenue :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8083/api/philosophers/2/eat?firstFork=2&secondFork=3"
```

Consulter les réservations :

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/supervisor/forks"
```

Libérer les fourchettes du philosophe 1 :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/finish?firstFork=1&secondFork=2"
```

Le superviseur vérifie que le philosophe qui libère les fourchettes en est bien le propriétaire.

## 6. Tester Kafka et le moniteur (TP3)

Chaque réservation acceptée publie un événement `START_EATING`. Chaque libération acceptée publie un événement `FINISH_EATING`. Le service moniteur consomme le topic `philosopher-events` et conserve le dernier état connu de chaque philosophe.

Consulter l'état observé :

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/monitor/philosophers"
```

Consulter le nombre d'événements reçus :

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/monitor/events"
```

L'état du moniteur est en mémoire : il est reconstruit à partir des événements relus par le consommateur après son redémarrage, selon la politique de rétention et les offsets Kafka. Il ne s'agit pas d'une base de données persistante applicative.

## 7. Tester la découverte de services (TP4)

Ouvrir [http://localhost:8761](http://localhost:8761). Les services qui se sont enregistrés auprès d'Eureka apparaissent dans le registre.

Le service philosophe recherche `supervisor-service` dans le registre avant d'effectuer son appel REST. Si aucune instance n'est enregistrée, il utilise l'URL de secours configurée par `SUPERVISOR_URL`.

## 8. Tester la résilience (TP5)

Le service philosophe utilise :
- **Retry** : une seconde tentative pour les erreurs réseau temporaires ;
- **Circuit Breaker** : limite les appels vers un superviseur qui échoue de façon répétée ;
- **Fallback** : retourne HTTP 503 si le superviseur est indisponible ;
- **TimeLimiter** : limite à trois secondes l'attente de l'appel asynchrone au superviseur.

Pour tester l'indisponibilité, arrêtez le conteneur du superviseur :

```powershell
docker compose stop supervisor-service
```

Puis envoyez une demande :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/3/eat?firstFork=3&secondFork=4"
```

Le service philosophe finit par retourner une réponse HTTP 503. Ce scénario vérifie surtout le Retry, le Circuit Breaker et le fallback. Le TimeLimiter protège les appels asynchrones qui dépassent la durée configurée.

Redémarrer le superviseur :

```powershell
docker compose start supervisor-service
```

## 9. Tests automatisés

Depuis la racine du projet :

```powershell
mvn clean verify
```

Les tests couvrent notamment :
- l'attribution et le refus de réservation ;
- la libération par le propriétaire ;
- un scénario de concurrence avec plusieurs demandes simultanées ;
- la mise à jour de l'état du moniteur à la réception d'événements.

Les tests unitaires du moniteur ne remplacent pas encore un test d'intégration Kafka qui démarre un broker réel.

## 10. État d'avancement des notions des TPs

| TP | Notion | État dans le dépôt |
| --- | --- | --- |
| TP1 | Instances Spring Boot et conteneurisation Docker | Images Docker et Compose ajoutés ; deux instances du philosophe prévues |
| TP2 | Communication REST entre microservices | Implémentée |
| TP3 | Producteur Kafka, consommateur et suivi des événements | Producteur, topic et moniteur ajoutés ; tests d'intégration Kafka à compléter |
| TP4 | Enregistrement et découverte de services | Serveur Eureka et clients ajoutés |
| TP5 | Fallback, Retry, Circuit Breaker et TimeLimiter | Configurés dans le service philosophe |

Le statut technique doit être confirmé par une exécution locale de `mvn clean verify` et de `docker compose up --build`. Une configuration présente dans le dépôt n'est pas considérée comme validée tant que ces commandes n'ont pas été exécutées avec succès.

## 11. Périmètre restant hors du socle des TPs

Les fonctionnalités suivantes relèvent des autres parties du cahier des charges et ne sont pas déclarées terminées par cette mise à jour :
- protocole distribué par jetons entre philosophes ;
- coordination distribuée avancée et ZooKeeper ;
- déploiement Kubernetes ;
- tests de charge et campagnes de panne approfondies ;
- persistance durable de l'état du moniteur.

Le détail de la correspondance avec le cahier des charges est maintenu dans [docs/avancement-cahier-des-charges.md](docs/avancement-cahier-des-charges.md).
