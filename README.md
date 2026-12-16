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
Unter Settings → Secrets and variables → Actions zwei Repository-Secrets setzen:

- `GOOGLE_SERVICES_JSON`: aktualisierte Firebase Android-Konfigurationsdatei.
- `KLABER_SIGNING_JSON`: privates JSON-Paket mit Base64-PKCS12-Keystore, Store-Passwort, Alias und Key-Passwort.

Den privaten Schlüssel und das JSON-Paket niemals ins Repository einchecken. Ein geschütztes Offline-Backup aufbewahren. In Firebase den SHA-1 und SHA-256 des dauerhaften Schlüssels hinzufügen, Google-Anmeldung aktivieren und die Konfiguration erneut herunterladen. Da frühere Debug-APKs andere Signaturen haben, ist vor der ersten Installation der stabil signierten APK eine Deinstallation erforderlich (lokale Daten gehen verloren).

Alle Push-Builds und manuell gestarteten Builds verwenden die stabile Signatur, sobald das Secret eingerichtet ist. Der Build prüft den SHA-1 gegen den Firebase Android OAuth-Client und stellt nur bei Übereinstimmung die signierte APK bereit. Ohne Signatur-Secret wird nur der Debug-Prototyp gebaut. Die Veröffentlichung als GitHub Release erfolgt separat.

## Online-Lobby (V1.3)
In Firebase Authentication Google-Anmeldung aktivieren, Cloud Firestore im Native-Modus anlegen und die Regeln aus `firestore.rules` veröffentlichen (z. B. `firebase deploy --only firestore:rules --project balaz-klaber` nach Anmeldung mit berechtigtem Konto). Die Regeln vor Produktionsbetrieb im Emulator prüfen. Die Lobby enthält nur Sitzplatz-UIDs, Sichtbarkeit und Erstellungszeit; keine E-Mails und keine Karten. Private Tische sind nicht öffentlich aufgelistet, aber über ihren zufälligen Einladungscode für angemeldete Nutzer zugänglich. Die Suche wählt zufällig unter bis zu 30 öffentlichen Tischen mit freien Plätzen. Sitzplätze bleiben beim Verlassen des Bildschirms oder App-Abbruch erhalten; zum Freigeben ausdrücklich „Tisch verlassen“ nutzen. Automatische Bereinigung, KI-Ersatzspieler, feste Teams im Spiel und synchronisierte Spielzüge sind noch nicht implementiert.

## Signierten Build prüfen
Nach dem Hinterlegen beider Actions-Secrets einen neuen Build starten. Unter Actions muss das Artefakt `Magyar-Klaber-signed` erscheinen. `Magyar-Klaber-prototype` ist ein Debug-Build. Bei einer SHA-1-Abweichung bricht der signierte Build ab.
