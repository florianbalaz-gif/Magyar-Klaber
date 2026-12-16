package de.balaz.klaber;

import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.EditText;
import android.widget.Toast;
import com.google.firebase.firestore.*;
import java.util.*;

final class KlaberLobby {
    private final MainActivity a;
    private final FirebaseFirestore db;
    private final String uid;
    private final SharedPreferences prefs;
    private ListenerRegistration listener;
    private String roomId;
    private boolean active = true;
    private boolean busy;

    KlaberLobby(MainActivity a) {
        this.a = a;
        uid = Objects.requireNonNull(a.account.user()).getUid();
        db = FirebaseFirestore.getInstance();
        prefs = a.getSharedPreferences("klaber_lobby", 0);
    }
    void open() {
        String saved = prefs.getString(uid, null);
        if (saved != null) watch(saved);
        else home();
    }
    void close() {
        active = false;
        stopListener();
    }
    void back() {
        if (busy) { message("Vorgang läuft noch."); return; }
        close();
        a.menu();
    }
    private void stopListener() {
        if (listener != null) { listener.remove(); listener = null; }
    }
    private void home() {
        if (!active) return;
        stopListener();
        roomId = null;
        busy = false;
        a.base();
        a.label("MAGYAR KLÁBER · ONLINE");
        a.label("Vier Spieler · Zwei Teams");
        a.button("Zufälligen Tisch finden", this::matchmake);
        a.button("Privaten Tisch erstellen", () -> create(false));
        EditText code = new EditText(a);
        code.setSingleLine(true);
        code.setHint("Einladungscode");
        a.root.addView(code);
        a.button("Einladung beitreten", () -> {
            String id = code.getText().toString().trim();
            if (!id.matches("[A-Za-z0-9]{20}")) { message("Bitte einen gültigen Einladungscode eingeben."); return; }
            join(id);
        });
        a.button("Zurück", this::back);
        a.label("Lobby-Vorschau · Online-Kartenspiel folgt");
    }
    private DocumentReference ref(String id) { return db.collection("klaberRooms").document(id); }
    private void matchmake() {
        if (!active || busy) return;
        busy = true;
        db.collection("klaberRooms").whereEqualTo("isPublic", true).limit(30)
            .get(Source.SERVER).addOnSuccessListener( result -> {
                if (!active) return;
                List<String> options = new ArrayList<>();
                for (DocumentSnapshot doc : result.getDocuments()) {
                    List<String> players = players(doc);
                    if (players.contains(uid)) { watch(doc.getId()); return; }
                    if (players.size() > 0 && players.size() < 4) options.add(doc.getId());
                }
                busy = false;
                if (options.isEmpty()) create(true);
                else { Collections.shuffle(options); join(options.get(0)); }
            }).addOnFailureListener( e -> fail("Tischsuche fehlgeschlagen. Verbindung und Firestore prüfen."));
    }
    private void create(boolean isPublic) {
        if (!active || busy) return;
        busy = true;
        DocumentReference room = db.collection("klaberRooms").document();
        Map<String,Object> data = new HashMap<>();
        data.put("isPublic", isPublic);
        data.put("players", Collections.singletonList(uid));
        data.put("createdAt", FieldValue.serverTimestamp());
        room.set(data).addOnSuccessListener( v -> {
            save(room.getId());
            if (active) watch(room.getId());
        }).addOnFailureListener( e -> fail("Tisch konnte nicht erstellt werden. Firestore prüfen."));
    }
    private void join(String id) {
        if (!active || busy) return;
        busy = true;
        DocumentReference room = ref(id);
        db.runTransaction(tx -> {
            DocumentSnapshot snap = tx.get(room);
            if (!snap.exists()) throw new FirebaseFirestoreException("Tisch nicht gefunden", FirebaseFirestoreException.Code.NOT_FOUND);
            List<String> seats = players(snap);
            if (seats.contains(uid)) return null;
            if (seats.size() >= 4) throw new FirebaseFirestoreException("Tisch ist voll", FirebaseFirestoreException.Code.ABORTED);
            seats.add(uid);
            tx.update(room, "players", seats);
            return null;
        }).addOnSuccessListener( v -> {
            save(id);
            if (active) watch(id);
        }).addOnFailureListener( e -> fail("Beitritt fehlgeschlagen. Tisch voll, nicht gefunden oder keine Verbindung."));
    }
    private void save(String id) { prefs.edit().putString(uid, id).apply(); }
    private void forget() { prefs.edit().remove(uid).apply(); }
    private void watch(String id) {
        if (!active) return;
        stopListener();
        busy = false;
        roomId = id;
        a.base();
        a.label("Tisch wird geladen …");
        a.button("Zurück", this::back);
        listener = ref(id).addSnapshotListener((snap, error) -> {
            if (!active || !id.equals(roomId)) return;
            if (error != null) { message("Tisch nicht erreichbar."); a.base(); a.label("Verbindung zum Tisch fehlgeschlagen"); a.button("Erneut versuchen", () -> watch(id)); a.button("Zurück", this::back); return; }
            if (snap == null) return;
            if (snap.getMetadata().isFromCache() && !snap.exists()) return;
            if (!snap.exists() || !players(snap).contains(uid)) { forget(); home(); return; }
            if (!busy) render(id, snap);
        });
    }
    private void render(String id, DocumentSnapshot snap) {
        List<String> seats = players(snap);
        a.base();
        a.label(Boolean.TRUE.equals(snap.getBoolean("isPublic")) ? "ÖFFENTLICHER TISCH" : "PRIVATER TISCH");
        a.label(seats.size() + " / 4 Spieler");
        for (int i = 0; i < 4; i++) {
            String who = i >= seats.size() ? "Freier Platz" : (uid.equals(seats.get(i)) ? "Du" : "Spieler verbunden");
            a.label("Platz " + (i+1) + " · Team " + ((i%2)+1) + " · " + who);
        }
        a.label(snap.getMetadata().isFromCache() ? "Offline · letzter bekannter Stand" : (seats.size()==4 ? "Tisch voll · Spielfunktion noch in Entwicklung" : "Warte auf Mitspieler …"));
        a.label("Einladungscode: " + id);
        a.button("Freunde einladen", () -> {
            Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Magyar Kláber – Einladungscode: " + id);
            a.startActivity(Intent.createChooser(share, "Kláber-Einladung teilen"));
        });
        a.button("Tisch verlassen", () -> leave(id));
        a.button("Zurück zum Menü (Platz behalten)", this::back);
    }
    private void leave(String id) {
        if (!active || busy) return;
        busy = true;
        DocumentReference room = ref(id);
        db.runTransaction(tx -> {
            DocumentSnapshot snap = tx.get(room);
            if (!snap.exists()) return null;
            List<String> seats = players(snap);
            if (!seats.remove(uid)) return null;
            if (seats.isEmpty()) tx.delete(room);
            else tx.update(room, "players", seats);
            return null;
        }).addOnSuccessListener( v -> {
            forget();
            if (active) home();
        }).addOnFailureListener( e -> fail("Tisch konnte nicht verlassen werden. Bitte erneut versuchen."));
    }
    private static List<String> players(DocumentSnapshot snap) {
        List<String> out = new ArrayList<>();
        Object raw = snap.get("players");
        if (raw instanceof List<?>) for (Object value : (List<?>)raw) if (value instanceof String) out.add((String)value);
        return out;
    }
    private void fail(String text) {
        busy = false;
        if (active) message(text);
    }
    private void message(String text) { Toast.makeText(a, text, Toast.LENGTH_LONG).show(); }
}
