\# AI Study Assistant



An intelligent study companion designed to help students organize their learning, understand course materials, and study more effectively using Artificial Intelligence.



\## Overview



\*\*AI Study Assistant\*\* is a mobile application powered by a Spring Boot backend and Google's Gemini AI. It aims to provide students with AI-assisted learning tools through a centralized platform.



The project combines an Android application, a RESTful backend, and AI integration.



\## Features



\- \*\*AI Chat:\*\* Interact with Gemini to ask questions and get explanations.

\- \*\*Document \& Image Upload:\*\* Add study materials and images for AI-assisted analysis.

\- \*\*Study Summaries:\*\* Generate concise summaries of learning materials.

\- \*\*Quiz Generation:\*\* Create quizzes to test your understanding.

\- \*\*Flashcards:\*\* Support memorization and revision.

\- \*\*Subject Organization:\*\* Organize learning materials by subject.

\- \*\*User Authentication:\*\* Secure access to the application.



\## Architecture



The application follows a client-server architecture:



```text

Android Application

&#x20;      |

&#x20;      | REST API

&#x20;      v

Spring Boot Backend

&#x20;      |

&#x20;      +------ MySQL Database

&#x20;      |

&#x20;      +------ Google Gemini AI

```



\## Technologies Used



| Component | Technologies |

|---|---|

| Mobile Application | Android, Java |

| Backend | Java, Spring Boot |

| Database | MySQL |

| AI Integration | Google Gemini API |

| API Communication | REST API |

| Build Tool | Gradle, Maven |

| Version Control | Git, GitHub |



\## Project Structure



```text

AI-Study-Assistant/

│

├── AIStudyAssistant\_Android/

│   └── AIStudyAssistant/

│       └── Android application

│

├── ai-study-backend/

│   └── ai-study-backend/

│       ├── src/

│       ├── pom.xml

│       ├── docker-compose.yml

│       └── README.md

│

└── .gitignore

```



\## Getting Started



\### Prerequisites



\- Android Studio

\- JDK

\- MySQL

\- Android SDK

\- Google Gemini API key



\### Backend Configuration



1\. Navigate to the backend project directory.

2\. Configure your database connection.

3\. Configure your Gemini API key.

4\. Set the required environment variables.

5\. Run the Spring Boot application.



\*\*Important:\*\* Keep your API keys, passwords, and private configuration files out of version control.



\### Android Application



1\. Open the Android project in Android Studio.

2\. Configure the backend API base URL.

3\. Build and run the application on an emulator or Android device.



\## Security



Sensitive configuration values must be stored locally and must never be committed to the repository.



\## Project Status



The project is under development. New features and improvements are being added progressively.



\---



\*\*Developed as a software engineering project.\*\*

