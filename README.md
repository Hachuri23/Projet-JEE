# Projet JEE — Philosophes distribués

## 1. Présentation du projet

Ce projet implémente le problème classique des **philosophes mangeurs** à l'aide de microservices Spring Boot.

Plusieurs philosophes partagent des fourchettes. Pour pouvoir manger, chaque philosophe doit réserver deux fourchettes. Le système doit empêcher deux philosophes d'utiliser simultanément la même fourchette.

Ce premier incrément repose sur deux microservices indépendants :

| Service | Port | Rôle |
| --- | ---: | --- |
| `supervisor-service` | 8081 | Gère les réservations des fourchettes |
| `philosopher-service` | 8080 | Permet à un philosophe de demander et libérer ses fourchettes |

Le superviseur centralise les réservations et garantit qu'une fourchette ne peut être attribuée qu'à un seul philosophe à la fois.

## 2. Prérequis

Avant de commencer, assurez-vous d'avoir installé :

- **Java 17**
- **Maven 3.9 ou supérieur**
- **Git**

Pour vérifier les installations dans PowerShell :

```powershell
java -version
mvn -version
git --version
```

## 3. Récupérer et ouvrir le projet

Clonez le dépôt :

```powershell
git clone https://github.com/Hachuri23/Projet-JEE.git
cd Projet-JEE
```

Toutes les commandes Maven suivantes doivent être exécutées depuis la racine du dépôt, c'est-à-dire le dossier qui contient le `pom.xml` parent ainsi que les dossiers `supervisor-service` et `philosopher-service`.

## 4. Démarrer les microservices

Les deux services doivent fonctionner simultanément. Ouvrez donc **deux terminaux PowerShell** depuis la racine du projet.

### Terminal 1 — Démarrer le superviseur

```powershell
mvn -pl supervisor-service spring-boot:run
```

Le superviseur démarre sur [http://localhost:8081](http://localhost:8081).

Son rôle est de gérer les fourchettes disponibles et les réservations.

### Terminal 2 — Démarrer le service philosophe

```powershell
mvn -pl philosopher-service spring-boot:run
```

Le service philosophe démarre sur [http://localhost:8080](http://localhost:8080).

Il reçoit les demandes des philosophes et communique avec le superviseur pour réserver les fourchettes.

**À ce stade, les deux services doivent être démarrés pour pouvoir tester le projet.**

## 5. Essayer le projet : scénario pas à pas

Nous allons simuler deux philosophes qui essaient de manger avec des fourchettes partagées. Exécutez les commandes suivantes dans un troisième terminal PowerShell.

### Étape 1 — Le philosophe 1 demande deux fourchettes

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/eat?firstFork=1&secondFork=2"
```

Le philosophe 1 demande les fourchettes 1 et 2. Si elles sont disponibles, le superviseur les lui attribue.

### Étape 2 — Le philosophe 2 essaie de prendre une fourchette déjà réservée

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/2/eat?firstFork=2&secondFork=3"
```

Cette fois, le philosophe 2 demande les fourchettes 2 et 3. Mais la fourchette 2 est déjà utilisée par le philosophe 1.

**Résultat attendu :** la réservation est refusée, car deux philosophes ne peuvent pas posséder la même fourchette simultanément.

### Étape 3 — Vérifier l'état des fourchettes

Interrogez directement le superviseur :

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/supervisor/forks"
```

Cette requête permet de consulter l'état des réservations et de vérifier quelles fourchettes sont occupées.

### Étape 4 — Le philosophe 1 termine son repas

Le philosophe 1 libère ses deux fourchettes :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/finish?firstFork=1&secondFork=2"
```

Les fourchettes 1 et 2 redeviennent disponibles.

### Étape 5 — Le philosophe 2 réessaie

Relancez la demande du philosophe 2 :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/2/eat?firstFork=2&secondFork=3"
```

Cette fois, les deux fourchettes sont disponibles et la réservation peut être acceptée.

Vous venez de tester le fonctionnement principal du projet.

## 6. Tester la concurrence

Le projet contient un test de concurrence qui envoie plusieurs demandes de réservation sur les mêmes fourchettes.

L'objectif est de vérifier que :

- Plusieurs demandes peuvent arriver simultanément.
- Une fourchette ne peut jamais être attribuée à deux philosophes différents.
- Une seule réservation concurrente peut obtenir les fourchettes concernées.

Pour lancer les tests du projet, exécutez depuis la racine :

```powershell
mvn clean verify
```

Cette commande compile les deux services et exécute les tests automatisés.

## 7. Tester la résilience

Le projet intègre un mécanisme de résilience avec un **Retry** et un **Circuit Breaker**.

L'objectif est de vérifier le comportement du service philosophe lorsque le superviseur devient indisponible.

1. Démarrez les deux microservices.
2. Arrêtez le superviseur en interrompant son terminal avec `Ctrl + C`.
3. Envoyez une nouvelle demande de réservation :

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/3/eat?firstFork=3&secondFork=4"
```

**Résultat attendu :**

- Le service philosophe tente de contacter le superviseur.
- Il effectue une nouvelle tentative en cas d'échec.
- Si le superviseur reste inaccessible, le service renvoie une réponse HTTP 503 (*Service Unavailable*).
- Le Circuit Breaker limite temporairement les appels vers le service défaillant.

Redémarrez le superviseur pour reprendre les essais.

## 8. Intégration continue

Le workflow GitHub Actions situé dans `.github/workflows/maven.yml` lance `mvn clean verify` avec Java 17 lors des push et des pull requests.

## 9. État actuel du projet

Ce premier incrément constitue une base de communication entre microservices.

| Fonctionnalité | État |
| --- | --- |
| Architecture Spring Boot à deux microservices | Implémentée |
| Communication HTTP entre les services | Implémentée |
| Réservation centralisée des fourchettes | Implémentée |
| Libération des fourchettes | Implémentée |
| Protection contre les réservations concurrentes | Testée |
| Retry et Circuit Breaker | Implémentés |
| Workflow GitHub Actions | Configuré |
| Protocole distribué par jetons | À développer |
| Kafka | À développer |
| ZooKeeper | À développer |
| Tests de charge avancés | À développer |
| Docker et Kubernetes | À développer |

Pour comprendre la correspondance entre le cahier des charges, les TPs et les fonctionnalités restantes, consultez [docs/avancement-cahier-des-charges.md](docs/avancement-cahier-des-charges.md).

## 10. Résumé : démarrage rapide

**Terminal 1 — Superviseur :**

```powershell
mvn -pl supervisor-service spring-boot:run
```

**Terminal 2 — Philosophe :**

```powershell
mvn -pl philosopher-service spring-boot:run
```

**Terminal 3 — Tester les interactions :**

```powershell
# Philosophe 1 demande les fourchettes 1 et 2
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/eat?firstFork=1&secondFork=2"

# Philosophe 2 essaie d'utiliser la fourchette 2
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/2/eat?firstFork=2&secondFork=3"

# Vérifier les réservations
Invoke-RestMethod -Uri "http://localhost:8081/api/supervisor/forks"

# Philosophe 1 libère ses fourchettes
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/1/finish?firstFork=1&secondFork=2"

# Philosophe 2 réessaie
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/philosophers/2/eat?firstFork=2&secondFork=3"
```

Vous pouvez maintenant observer les interactions entre les deux microservices et comprendre comment les réservations sont gérées.
