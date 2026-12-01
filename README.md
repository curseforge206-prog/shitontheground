# Toilet Survival + Hemodynamics (integrazione privata)

Progetto per Minecraft Java 1.20.1 / Forge 47.3.0 / Java 17.

## Integrazione effettuata nei sorgenti
- Usa il motore originale di particelle e fisica di Hemodynamics, non una nuova particella sostitutiva.
- Ricolora la palette RED originale in marrone.
- Richiama lo spruzzo originale direzionale solo quando il giocatore evacua a terra.
- Richiama l'esplosione originale di Hemodynamics solo quando la barra intestinale provoca l'esplosione.
- Disabilita il sanguinamento automatico da danno, così le normali uccisioni dei mob non dovrebbero produrre schizzi.
- Mantiene gli elementi, i modelli, le texture e i suoni di Toilet Survival.
- Corretto il controllo GitHub Actions: non richiede più `strain_done.ogg`.

## Dipendenza
Il progetto integra le classi di Hemodynamics nel JAR di Toilet Survival.
Forge richiede comunque la libreria **Architectury API per Forge 1.20.1**.
Non tenere anche la JAR originale di Hemodynamics nella cartella `mods`, perché le sue classi sono già incluse qui.

## Compilazione
1. Carica tutti i file di questa cartella nel repository GitHub, mantenendo le cartelle.
2. Apri **Actions** e avvia `Build ToiletSurvival` (oppure fai un commit/push).
3. Scarica l'artifact `ToiletSurvival` dalla compilazione completata.
4. Metti `ToiletSurvival.jar` nella cartella `mods` insieme ad Architectury API.

## Nota di verifica
Il progetto è stato preparato a livello di sorgenti e configurazione. Prima dell'uso in un mondo importante,
avvia Minecraft con una copia del mondo e verifica gli effetti in gioco: la compilazione GitHub e il test
runtime non sono stati eseguiti da questa cartella.
