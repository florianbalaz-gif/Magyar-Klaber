# Magyar Kláber

Eigenständige Android-App für ungarisches Kláber.

## V1 – geplanter Umfang
- Vier Spieler, zwei Teams, ungarisches Blatt (Eichel, Blatt, Herz, Schellen).
- Reizen, Trumpf, Terz, Quart, Quint, Sixt, Bella während des Spiels (König und Ober der Trumpffarbe).
- Offline mit drei lokalen KI-Spielern; Online-Lobby, private Einladungen und optionale KI-Ersatzspieler.
- Google-Anmeldung, Firebase Spark ohne Abrechnung.
- Premium-Spieltisch, optionale lizenzierte oder originale instrumentale Musik.
- APK-Verteilung über GitHub Releases, stabile APK-Signatur und Updateprüfung ohne Play Store.

## Status
Android-Offline-Prototyp und Google-Anmeldecode vorhanden. Online-Lobby mit zufälliger Tischsuche und privaten Einladungscodes implementiert; Online-Kartenspiel und vollständige Spieltests stehen aus. Die signierte APK und die Google-Anmeldung sind erst nach erfolgreichem Build und Gerätetest bestätigt.

## Firebase und stabile APK-Signatur
Unter Settings → Secrets and variables → Actions folgende Repository-Secrets setzen:

- `GOOGLE_SERVICES_JSON`: vollständige Firebase Android-Konfigurationsdatei.
- `KLABER_KEYSTORE_BASE64`: Base64-Inhalt des privaten, dauerhaft aufbewahrten APK-Keystores.
- `KLABER_KEYSTORE_PASSWORD`: Keystore-Passwort.
- `KLABER_KEY_ALIAS`: Schlüsselalias.
- `KLABER_KEY_PASSWORD`: Schlüsselpasswort.

Der private Schlüssel darf nie ins Repository gelangen. Für Updates muss derselbe Schlüssel verwendet werden wie bei der bereits installierten App. Bei einer neuen Erstinstallation kann ein neuer Schlüssel verwendet werden; dessen SHA-1 muss zuerst in Firebase registriert und die Konfigurationsdatei aktualisiert werden. Google als Anmeldemethode in Firebase Authentication aktivieren.

Automatische Push-Builds erzeugen nur einen Debug-Prototyp. Unter Actions → Android prototype → Run workflow wird zusätzlich eine Release-APK erstellt und ihr SHA-1 gegen den Android-OAuth-Eintrag geprüft. Nur bei erfolgreicher Prüfung wird `Magyar-Klaber-signed` als separates Build-Artefakt hochgeladen. Die Veröffentlichung als GitHub Release erfolgt separat. Debug-Prototypen sind nicht für reguläre Updates geeignet.

## Online-Lobby (V1.3)
In Firebase Authentication Google-Anmeldung aktivieren, Cloud Firestore im Native-Modus anlegen und die Regeln aus `firestore.rules` veröffentlichen (z. B. `firebase deploy --only firestore:rules --project balaz-klaber` nach Anmeldung mit berechtigtem Konto). Die Regeln vor Produktionsbetrieb im Emulator prüfen. Die Lobby enthält nur Sitzplatz-UIDs, Sichtbarkeit und Erstellungszeit; keine E-Mails und keine Karten. Private Tische sind nicht öffentlich aufgelistet, aber über ihren zufälligen Einladungscode für angemeldete Nutzer zugänglich. Die Suche wählt zufällig unter bis zu 30 öffentlichen Tischen mit freien Plätzen. Sitzplätze bleiben beim Verlassen des Bildschirms oder App-Abbruch erhalten; zum Freigeben ausdrücklich „Tisch verlassen“ nutzen. Automatische Bereinigung, KI-Ersatzspieler, feste Teams im Spiel und synchronisierte Spielzüge sind noch nicht implementiert.
