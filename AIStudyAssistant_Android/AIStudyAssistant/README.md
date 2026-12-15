# AI Study Assistant - Application Android (Java + XML)

> Le backend correspondant est dans le dossier `ai-study-backend` (voir son README).
> Le design Material (en-tetes degrades, cartes arrondies) est deja integre dans les layouts.

## 1. Ouvrir le projet
1. Android Studio > File > Open > choisir le dossier `AIStudyAssistant`.
2. Attendre le Gradle Sync (Internet necessaire la 1ere fois).
3. Lancer sur un emulateur (Run).

Le projet n'a pas ete compile dans Android Studio avant livraison : si une erreur
apparait au sync, envoie le message exact pour correction.

## 2. Pointer vers le backend
Fichier : `app/src/main/java/com/fsb/aistudyassistant/config/ApiConfig.java`

| Cas | BASE_URL |
|-----|----------|
| Emulateur Android | `http://10.0.2.2:8080/` |
| Telephone reel (meme Wi-Fi que le PC) | `http://IP_DU_PC:8080/` |
| Production | `https://ton-domaine/` (puis retirer `usesCleartextTraffic` du Manifest) |

## 3. Integrer le design Figma
Figma ne genere pas de XML Android utilisable directement. Methode :
1. Pour chaque ecran Figma, remplacer le contenu du fichier layout correspondant
   (`res/layout/activity_xxx.xml`) par le design en XML (ConstraintLayout recommande).
2. **Garder les memes `android:id`** que ceux du tableau ci-dessous : le code Java
   (qui parle deja au backend) les retrouve avec `findViewById`.
3. Types attendus : si le code attend un `Button` / `EditText`, utiliser
   `MaterialButton` / `TextInputEditText` (ce sont des sous-classes, ca marche).
4. Couleurs/polices Figma : `res/values/colors.xml` et `themes.xml`.
5. Si l'ecran Figma a un element en plus (image, icone), il n'a pas besoin d'id.
   Si un id du tableau manque dans ton layout, l'application plante au lancement
   de l'ecran (NullPointerException).

| Layout | Ids obligatoires | Type |
|--------|------------------|------|
| activity_login | etEmail, etPassword, btnLogin, tvGoRegister | EditText, EditText, Button, TextView |
| activity_register | etFirstName, etLastName, etEmail, etPassword, btnRegister | EditText x4, Button |
| activity_notes | etSearch, rvNotes, fabAddNote, btnDashboard, btnPomodoro, btnLogout | EditText, RecyclerView, View, Button x3 |
| item_note | tvNoteTitle, tvNoteSubject | TextView x2 |
| activity_note_editor | spinnerSubject, etTitle, etContent, btnSave, btnDelete, btnSummary, btnQuiz, btnFlashcards | Spinner, EditText x2, Button x5 |
| activity_quiz | tvQuizProgress, tvQuestion, rgOptions, rbA, rbB, rbC, rbD, btnNext | TextView x2, RadioGroup, RadioButton x4, Button |
| activity_flashcards | tvCardProgress, cardFlash, tvCardSide, tvCardText, btnReview, btnKnown | TextView, View (clickable), TextView x2, Button x2 |
| activity_dashboard | tvTotalNotes, tvTotalQuizzes, tvAverageScore, tvTotalPomodoros, tvStudyMinutes, tvFlashcardsMastered | TextView x6 |
| activity_pomodoro | tvTimer, etWorkMinutes, btnStartPause, btnReset | TextView, EditText, Button x2 |

## 4. Contrat API (ce que le backend Spring Boot doit respecter)
Tous les endpoints sauf `/api/auth/**` exigent `Authorization: Bearer <accessToken>`.
Dates au format ISO `2026-12-10T14:30:00`. Erreur token expire = HTTP 401 (l'app
appelle alors automatiquement `/api/auth/refresh-token`).

### Auth
| Methode | URL | Body | Reponse |
|---------|-----|------|---------|
| POST | /api/auth/register | `{firstName,lastName,email,password}` | `{accessToken,refreshToken}` |
| POST | /api/auth/login | `{email,password}` | `{accessToken,refreshToken}` |
| POST | /api/auth/refresh-token | `{refreshToken}` | `{accessToken,refreshToken}` |

### Notes
| Methode | URL | Body | Reponse |
|---------|-----|------|---------|
| GET | /api/notes?q=&subjectId= | - | `[Note]` |
| GET | /api/notes/{id} | - | `Note` |
| POST | /api/notes | `{title,content,subjectId}` | `Note` |
| PUT | /api/notes/{id} | `{title,content,subjectId}` | `Note` |
| DELETE | /api/notes/{id} | - | 204 |
| GET | /api/subjects | - | `[{id,name,color}]` |

`Note = {id,title,content,subjectId,subjectName,createdAt,updatedAt}`

### IA
| Methode | URL | Body | Reponse |
|---------|-----|------|---------|
| POST | /api/ai/summarize | `{noteId,level}` | `{id,content,level,generatedAt}` |
| POST | /api/ai/quiz | `{noteId,numQuestions}` | `{id,title,questions:[{id,questionText,optionA,optionB,optionC,optionD}]}` |
| POST | /api/ai/flashcards | `{noteId,count}` | `{id,title,cards:[{id,question,answer,mastered}]}` |

Le quiz renvoye ne contient PAS la bonne reponse (elle revient avec la correction).

### Quiz, flashcards, stats, pomodoro
| Methode | URL | Body | Reponse |
|---------|-----|------|---------|
| POST | /api/quizzes/{id}/attempts | `{answers:[{questionId,selectedAnswer}]}` | `{attemptId,score,total,answers:[{questionId,selectedAnswer,correctAnswer,correct,explanation}]}` |
| PATCH | /api/flashcards/{id}/mastered | `{mastered:true}` | `Flashcard` |
| GET | /api/stats | - | `{totalNotes,totalQuizzes,averageScore,totalPomodoros,totalStudyMinutes,totalFlashcardsMastered}` |
| POST | /api/pomodoro/sessions | `{workDuration,breakDuration,completed,startTime,endTime}` | 200/201 |

## 5. Structure du code
```
com.fsb.aistudyassistant
  App.java                  initialise Retrofit
  config/ApiConfig.java     URL du serveur
  data/model/               objets JSON (requetes / reponses)
  data/network/             ApiService, RetrofitClient (JWT + refresh auto), ApiCallback
  data/local/TokenManager   JWT chiffre (EncryptedSharedPreferences)
  ui/auth | notes | quiz | flashcards | dashboard | pomodoro
```
