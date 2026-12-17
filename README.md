# Magyar Kláber

Android-Spiel für vier Plätze mit ungarischem Blatt, zwei Teams und drei KI-Gegnern im lokalen Spiel.

## Version 1.8

- Spielerprofil mit Name und Foto aus Galerie oder Kamera.
- Freundessuche, Anfragen, Freundesliste, Online-Anzeige und Einladungen.
- Öffentliche und private Tische, Einladungscode und WhatsApp-Teilen.
- Synchronisiertes Spiel mit Reizen, Meldungen, Bella, Kontra und verdeckten Spieleransichten.
- Neue Kartenillustrationen, App-Symbol und instrumentale Geigenmusik mit Lautstärkeregler.

## Online-Betrieb

Google-Anmeldung und Cloud Firestore müssen im bestehenden Firebase-Projekt aktiviert sein. Die Android-Konfiguration wird über `GOOGLE_SERVICES_JSON` in GitHub Actions eingebunden. Die Signatur verwendet weiterhin `KLABER_SIGNING_JSON`.

Die Spielleitung läuft auf dem Gerät des Tischleiters. Dieses muss die Online-Tischansicht geöffnet und eine Internetverbindung behalten. Bei einer Unterbrechung kann der Tischleiter den gespeicherten Tisch erneut öffnen. Der Tischleiter kann technisch alle Karten sehen und den Spielstand verändern. Für einen gegen manipulierte Clients geschützten Wettbewerbsbetrieb wäre ein eigener vertrauenswürdiger Server erforderlich.

### Firebase einrichten

Die neuen Regeln und die Einladungsseite müssen einmal im zugehörigen Firebase-Projekt veröffentlicht werden. Mit einem berechtigten Firebase-Konto im Projektordner ausführen:

```sh
firebase deploy --only firestore:rules,hosting --project PROJEKT_ID
```

PROJEKT_ID entspricht dem Projekt in der Android-Datei google-services.json. Die Einladungslinks verwenden https://PROJEKT_ID.web.app/invite?table=CODE. Ohne Hosting-Veröffentlichung kann der Code weiterhin manuell eingegeben werden. Es werden keine privaten Schlüssel im Repository benötigt.

Die bisherigen Firebase-Spark-Grenzen gelten weiterhin. Die App verwendet keine Cloud Functions. Die dauerhafte Verfügbarkeit hängt von Firebase und dem Gerät des Tischleiters ab.

## Prüfen

GitHub Actions baut die APK und führt die lokalen Spielsimulationen aus. Signierte Builds benötigen die beiden oben genannten Secrets. Ein Geräte- und Mehrspieler-Test mit einem veröffentlichten Firebase-Projekt bleibt erforderlich.

Die Spielsimulation lässt sich mit Java 17 ausführen:

```sh
mkdir -p /tmp/klaber-test
src=app/src/main/java/de/balaz/klaber
javac -d /tmp/klaber-test "$src"/Klaber{Rules,Deal,Bidding,Trick,Melds,Kontra,AI}.java "$src"/OnlineGame.java tests/OnlineGameTest.java
java -cp /tmp/klaber-test de.balaz.klaber.OnlineGameTest
```


## Web-App und Crossplay

Die Web-App liegt unter `hosting/`. Sie nutzt dasselbe Firestore-Projekt, dieselben Tischcodes, Spieleransichten und Befehle wie Android. Ein Tisch kann von Android oder vom Browser geleitet werden. Die Tischleitung muss geöffnet bleiben. Der Tischleiter kann technisch alle Karten sehen und den Spielstand verändern.

Die Web-App bietet lokales Spiel gegen drei KI-Spieler, Online-Tische, Platzwahl, Google-Anmeldung, Einladungslinks, Musik und Sprachausgabe. Sie ist als PWA installierbar. Der Browser benötigt für Online-Spiele eine Internetverbindung.

Firebase Hosting muss im Projekt eingerichtet sein. Die Web-Konfiguration wird von `/__/firebase/init.json` geladen. Google-Anmeldung muss für die Hosting-Domain zugelassen sein. Die GitHub-Aktion veröffentlicht Hosting, falls `FIREBASE_SERVICE_ACCOUNT` oder `FIREBASE_TOKEN` und `GOOGLE_SERVICES_JSON` eingerichtet sind und das Konto Hosting-Rechte besitzt. Ohne diese Zugangsdaten wird die Veröffentlichung übersprungen. Die Firestore-Regeln müssen ebenfalls im zugehörigen Projekt veröffentlicht sein.

Die GitHub-Aktion vergleicht Java- und JavaScript-Spielstände anhand von 100 reproduzierbaren Partien. Lokal lassen sich die Tests mit Java 17+ und Node.js ausführen:

```sh
mkdir -p /tmp/klaber-cross
src=app/src/main/java/de/balaz/klaber
javac -d /tmp/klaber-cross "$src"/Klaber{Rules,Deal,Bidding,Trick,Melds,Kontra,AI}.java "$src"/OnlineGame.java tests/CrossplayFixture.java
java -cp /tmp/klaber-cross de.balaz.klaber.CrossplayFixture > /tmp/klaber-fixtures
node tests/crossplay.mjs /tmp/klaber-fixtures
```

Ein echter Geräte-/Browser-Test mit dem veröffentlichten Firebase-Projekt steht zusätzlich aus. Firestore-Kontingente gelten gemeinsam für beide Plattformen.
