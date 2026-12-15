# AI Study Assistant - Backend (Spring Boot 3.5 + MySQL + Gemini)

API REST pour l'application Android. Tous les endpoints respectent le contrat decrit
dans le README du projet Android (`AIStudyAssistant`).

## Prerequis
- **Java 17 ou plus** (JDK, pas seulement JRE)
- **IntelliJ IDEA Community** (recommande : il contient Maven) ou Maven 3.9+
- **MySQL 8** : soit Docker (recommande), soit MySQL/XAMPP installe
- Une **cle Gemini gratuite** : https://aistudio.google.com/apikey

## Demarrage en 4 etapes

### 1. Lancer MySQL
Avec Docker (dans ce dossier) :
```
docker compose up -d
```
Sans Docker : demarre ton MySQL local, puis regle le mot de passe dans
`application.properties` (`DB_USER` / `DB_PASSWORD`, par defaut root / root).
La base `ai_study_assistant` et toutes les tables sont creees automatiquement.

### 2. Donner ta cle Gemini
Copie `local.properties.example` en `local.properties` (meme dossier que `pom.xml`) et colle ta cle :
```
gemini.api-key=AIza...ta_cle...
```
Ce fichier est dans `.gitignore` : ne le publie jamais sur GitHub.

### 3. Lancer le serveur
- **IntelliJ** : File > Open > choisir `pom.xml` > "Open as Project". Attendre le chargement Maven,
  puis ouvrir `AiStudyAssistantApplication` et cliquer sur le triangle vert.
- **Terminal** (Maven installe) : `mvn spring-boot:run`

Succes = le log affiche `Started AiStudyAssistantApplication` et le serveur ecoute sur le port 8080.

### 4. Tester
Navigateur : http://localhost:8080/api/health doit afficher `{"status":"ok"}`.

Puis (PowerShell Windows) :
```
curl.exe -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d "{\"firstName\":\"Test\",\"lastName\":\"FSB\",\"email\":\"test@fsb.tn\",\"password\":\"motdepasse123\"}"
```
Tu dois recevoir `accessToken` et `refreshToken`.

## Connexion avec l'application Android
| Cas | `BASE_URL` dans `ApiConfig.java` |
|-----|-----------------------------------|
| Emulateur Android | `http://10.0.2.2:8080/` |
| Telephone reel | `http://IP_DU_PC:8080/` (meme Wi-Fi ; `ipconfig` pour l'IP ; autoriser le port 8080 dans le pare-feu Windows) |

Test rapide depuis le telephone : ouvrir `http://IP_DU_PC:8080/api/health` dans son navigateur.

## Ce qui est implemente
- Auth : inscription, connexion, refresh token avec rotation (7 jours), mots de passe BCrypt (facteur 12)
- JWT (HS256, 1 h), sessions stateless, reponse **401** si token absent/expire (l'app renouvelle alors le token)
- Notes (CRUD, recherche, filtre par matiere), matieres (5 matieres creees a l'inscription)
- IA Gemini : resume (3 niveaux), quiz QCM, flashcards ; cle uniquement cote serveur
- Limite de 10 requetes IA par minute et par utilisateur (HTTP 429)
- Correction des quiz cote serveur (la bonne reponse n'est jamais envoyee avant la soumission)
- Flashcards "maitrisees", statistiques, sessions Pomodoro
- Role ADMIN : `GET /api/admin/stats`. Pour promouvoir un compte :
  `UPDATE users SET role='ADMIN' WHERE email='test@fsb.tn';`
- Isolation des donnees : chaque requete est filtree par l'utilisateur du token

## Configuration (variables d'environnement ou application.properties)
`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (32 caracteres min, a changer en
production), `GEMINI_API_KEY`, `GEMINI_MODEL` (defaut `gemini-3.5-flash-lite`).

Le modele par defaut est lu depuis la documentation Google actuelle : `gemini-2.5-flash` est deprecie.
Si Google renomme un modele, change juste `GEMINI_MODEL`.

## Problemes frequents
| Symptome | Cause / solution |
|----------|------------------|
| `Communications link failure` | MySQL non demarre (`docker compose up -d`) |
| `Access denied for user 'root'` | Mauvais mot de passe : regler `DB_PASSWORD` |
| IA : 503 `GEMINI_API_KEY non configuree` | `local.properties` absent, ou lance depuis un autre dossier |
| IA : 502 `Gemini a refuse la requete` | Cle invalide ou modele indisponible : verifier `GEMINI_MODEL` |
| IA : 429 | Quota gratuit Gemini ou limite 10/min : attendre |
| App Android : `Erreur reseau` | Mauvaise `BASE_URL`, serveur eteint, ou pare-feu |
| IntelliJ : getters/setters en rouge | Installer/activer le plugin Lombok + "Enable annotation processing" |

## Limites connues (pistes d'amelioration)
- Les tags de notes ne sont pas implementes (l'application Android ne les utilise pas encore).
- Recherche de notes = filtre en memoire (suffisant pour un usage etudiant ; MySQL FULLTEXT pour aller plus loin).
- Reinitialisation du mot de passe par email : non implementee.
- Spring Boot 3.5 est utilise car il est stable ; migrer vers 4.x plus tard.
- Ce code n'a pas ete compile ni execute dans l'environnement de redaction : sa syntaxe Java a ete
  verifiee, mais le premier lancement peut reveler une erreur a corriger (envoyer le message d'erreur exact).

## Ajouts : matieres libres et pieces jointes
- Un nouveau compte n'a **aucune matiere** : elles se creent avec `POST /api/subjects {name,color}` et se suppriment avec `DELETE /api/subjects/{id}` (les notes sont conservees, sans matiere).
- Pieces jointes : `GET /api/notes/{id}/attachments`, `POST /api/notes/{id}/attachments` (multipart, champ `file`), `GET /api/attachments/{id}/download`, `DELETE /api/attachments/{id}`.
- Types acceptes : jpg, jpeg, png, gif, webp, pdf, txt, doc, docx, ppt, pptx, xls, xlsx. Maximum 15 Mo par fichier, 20 fichiers par note.
- Les fichiers sont stockes dans `<dossier utilisateur>/ai-study-uploads` (modifiable avec la propriete `app.upload-dir`), les informations dans la table `attachments`.

## L'IA utilise aussi les pieces jointes
Resume, quiz et flashcards partent du texte de la note + de ses pieces jointes :
- **Photos (jpg, png, webp, gif) et PDF** : envoyes directement a Gemini, qui les lit (cours manuscrit, schema, tableau...). 10 Mo maximum au total par requete, 10 fichiers maximum.
- **Word (.docx), PowerPoint (.pptx), Excel (.xlsx), texte (.txt)** : le serveur en extrait le texte (sans bibliotheque supplementaire).
- **Anciens formats .doc / .ppt / .xls** : non lus (a enregistrer en .docx/.pptx/.xlsx ou PDF). L'application affiche la liste des fichiers utilises et ignores.
