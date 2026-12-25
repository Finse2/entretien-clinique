Entretien clinique / Suivi — Windows x64

EntretienClinique.exe (livré séparément) est un lanceur Windows 64 bits
qui contient le fichier JAR original. Il nécessite Java 17+ accessible
dans JAVA_HOME, PATH, ou runtime\bin\javaw.exe à côté de l'exécutable.
Il extrait uniquement le JAR dans le dossier temporaire et le supprime
à la fermeture normale de Java. Il ne contient pas de données patient.
L'exécutable n'est pas signé numériquement.

Le code Java et le JAR original sont inclus. Le lanceur est écrit en C
freestanding et utilise uniquement les API Windows de base.

Reconstruction du lanceur sur Linux x86-64 :
  bash build-launcher.sh
Requiert GCC, GNU ld, Python 3. Le script inclut des tests simulant les
appels Windows et vérifiant les octets du JAR embarqué.
Les tests ne remplacent pas une exécution réelle sur Windows.

Alternative : construire une version portable avec Java inclus sur Windows :
  .\build-portable.ps1
Ce script nécessite un JDK complet 17+ et utilise jpackage. Il produit
le dossier portable-windows\EntretienClinique (conserver tout le dossier).
Ce script a été fourni pour une exécution sur Windows et n'a pas été
testé sur Windows dans cet environnement Linux.
