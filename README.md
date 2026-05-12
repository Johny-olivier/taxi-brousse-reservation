# Taxi-Brousse Réservation

## Description
Système de réservation de places de taxi-brousse. Ce projet permet de gérer les véhicules, les trajets, les clients et les réservations de billets pour un service de transport de type taxi-brousse.

## Technologies utilisées
- **Backend** : Spring Boot (Java)
- **Gestionnaire de dépendances** : Maven
- **Base de données** : SQL
- **Frontend** : Thymeleaf / HTML / CSS

## Structure du projet
- `src/main/java` : Code source Java (Controllers, Models, Repositories, Services).
- `src/main/resources` : Fichiers de configuration et templates (Thymeleaf).
- `sql/` : Scripts de base de données.
- `target/` : Fichiers compilés (exclus du contrôle de version).

## Installation et exécution
1. Clonez le dépôt.
2. Configurez votre base de données dans `src/main/resources/application.properties`.
3. Exécutez le projet avec Maven : `./mvnw spring-boot:run`.
