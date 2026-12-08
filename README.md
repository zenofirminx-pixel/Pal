# PAL — Votre réseau. Votre univers.

**Pal** est un écosystème social et technologique développé par Firmin. Il rassemble communication, partage de contenu et intelligence artificielle au sein d'une plateforme connectée.

Pal comprend une application Android native, des services backend indépendants et une plateforme web.

🌍 **Origine : DRC-USA 🇨🇩 🇺🇸**

🌐 **Site officiel :** https://pal-chip.vercel.app/

---

## Présentation de Pal

Pal est conçu pour permettre aux utilisateurs de communiquer, partager leurs expériences, découvrir des personnes et accéder à des outils intelligents.

### Pal Messenger

L'application Android propose plusieurs fonctionnalités sociales :

- Fil d'actualité et publications.
- Commentaires et réactions.
- Stories avec expiration après 24 heures.
- Profils publics.
- Recherche d'utilisateurs.
- Système d'amitié et demandes de connexion.
- Messagerie privée entre amis.
- Notifications.
- Gestion des utilisateurs bloqués.

### Pal AI

Un assistant intelligent intégré à l'application Android, conçu pour répondre aux questions et accompagner les utilisateurs dans leurs activités.

### L'assistant de Pal

Un chatbot accessible depuis le site officiel, reposant sur une infrastructure backend dédiée et des services d'intelligence artificielle.

---

## Architecture technique

Pal repose sur une architecture modulaire qui sépare l'application Android, les services backend et la plateforme web.

| Composant | Technologies |
|---|---|
| Application Android | Kotlin, Jetpack Compose |
| Interface Android | Jetpack Compose |
| Backend social | Node.js, API |
| Base de données | Firebase Firestore |
| Site officiel | React, Vite |
| Backend de l'assistant web | Node.js, OpenRouter |
| Hébergement | Vercel |
| Automatisation Android | GitHub Actions |

## Fonctionnalités et infrastructure

### Application Android

- Interface native développée avec Kotlin et Jetpack Compose.
- Navigation entre les différentes sections.
- Gestion des profils et des relations entre utilisateurs.
- Publications, commentaires et réactions.
- Gestion des stories.
- Messagerie privée.
- Intégration de Pal AI.

### Services backend

Les services backend assurent notamment :

- La gestion des utilisateurs.
- Les opérations sociales.
- Les publications et interactions.
- Les conversations.
- Les notifications.
- Les contrôles d'accès.
- La communication avec Firestore.

### Sécurité

Le projet comprend plusieurs mécanismes de sécurité :

- Gestion des sessions utilisateur.
- Cookies de session.
- Protection CSRF.
- Double authentification.
- Codes de récupération.
- Contrôle des accès aux conversations.
- Blocage des utilisateurs.

---

## Organisation des dépôts

L'écosystème Pal est organisé en plusieurs dépôts indépendants :

| Dépôt | Responsabilité |
|---|---|
| `Pal` | Application Android native |
| `Pal-apk` | Site officiel et distribution de l'APK |
| `Infinity-backend` | Backend de L'assistant de Pal |
| `Backend` | Backend des fonctionnalités sociales |

Le nom `Infinity-backend` est uniquement le nom technique d'un dépôt. Le produit présenté aux utilisateurs reste L'assistant de Pal.

## Configuration Android

- **Package :** `com.pal.app`
- **Langage :** Kotlin
- **Java :** 17
- **Compile SDK :** 35
- **Target SDK :** 35
- **Minimum SDK :** 26
- **Interface :** Jetpack Compose
- **Base de données :** Firebase Firestore

La compilation Android est automatisée avec GitHub Actions. Le workflow permet de générer un APK de débogage à partir du dépôt.

## Développement

Pal est un projet logiciel actif dont l'architecture et les fonctionnalités évoluent progressivement.

Les principes de développement sont :

- Préserver les fonctionnalités existantes.
- Maintenir la séparation des services.
- Garantir la cohérence entre application et backend.
- Éviter les régressions.
- Privilégier la sécurité et la stabilité.
- Améliorer continuellement l'expérience utilisateur.

## Identité visuelle

L'identité visuelle de Pal repose sur une palette sobre :

| Élément | Couleur |
|---|---|
| Bleu Pal | `#087BFF` |
| Noir | `#000000` |
| Fond des cartes | `#0D1015` |
| Texte principal | Blanc |
| Texte secondaire | `#8C929D` |

## Créateur

**Firmin — Créateur de Pal**

Pal est un projet indépendant qui vise à construire un écosystème numérique réunissant communauté, communication et intelligence artificielle.

---

**PAL — Votre réseau. Votre univers.**
