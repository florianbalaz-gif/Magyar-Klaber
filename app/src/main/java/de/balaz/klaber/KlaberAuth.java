package de.balaz.klaber;

import android.app.Activity;
import android.widget.Toast;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.ClearCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

final class KlaberAuth {
    private final Activity activity;
    private final FirebaseAuth auth;
    private final CredentialManager manager;
    private boolean busy;
    KlaberAuth(Activity activity) {
        this.activity = activity;
        auth = FirebaseApp.getApps(activity).isEmpty() ? null : FirebaseAuth.getInstance();
        manager = CredentialManager.create(activity);
    }
    boolean configured() {
        return auth != null && activity.getResources().getIdentifier("default_web_client_id", "string", activity.getPackageName()) != 0;
    }
    FirebaseUser user() { return auth == null ? null : auth.getCurrentUser(); }
    void login(Runnable refresh) {
        if (busy) return;
        if (!configured()) {
            message("Firebase-Konfiguration fehlt in dieser APK.");
            return;
        }
        int id = activity.getResources().getIdentifier("default_web_client_id", "string", activity.getPackageName());
        GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(activity.getString(id)).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder().addCredentialOption(option).build();
        busy = true;
        manager.getCredentialAsync(activity, request, null, activity.getMainExecutor(),
            new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                @Override public void onResult(GetCredentialResponse response) {
                    Credential c = response.getCredential();
                    if (!(c instanceof CustomCredential) || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) {
                        busy = false; message("Google-Anmeldung: unerwartete Antwort."); return;
                    }
                    try {
                        String token = GoogleIdTokenCredential.createFrom(c.getData()).getIdToken();
                        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                            .addOnCompleteListener(activity, task -> {
                                busy = false;
                                if (task.isSuccessful()) refresh.run();
                                else diagnostic("Firebase", task.getException());
                            });
                    } catch (RuntimeException e) {
                        busy = false; message("Google-Anmeldung konnte nicht verarbeitet werden.");
                    }
                }
                @Override public void onError(GetCredentialException e) {
                    busy = false; diagnostic("Google-Kontoauswahl", e);
                }
            });
    }
    void guest(Runnable refresh) {
        if (auth == null || busy) return;
        busy = true;
        auth.signInAnonymously().addOnCompleteListener(activity, task -> {
            busy = false;
            if (task.isSuccessful()) refresh.run();
            else diagnostic("Gastanmeldung", task.getException());
        });
    }
    void endGuest(Runnable refresh) {
        if (auth == null || auth.getCurrentUser() == null) return;
        if (!auth.getCurrentUser().isAnonymous()) return;
        auth.getCurrentUser().delete().addOnCompleteListener(activity, task -> {
            if (!task.isSuccessful()) auth.signOut();
            refresh.run();
        });
    }
    void logout(Runnable refresh) {
        if (auth == null || busy) return;
        auth.signOut();
        manager.clearCredentialStateAsync(new ClearCredentialStateRequest(), null, activity.getMainExecutor(),
            new CredentialManagerCallback<Void, ClearCredentialException>() {
                @Override public void onResult(Void unused) { }
                @Override public void onError(ClearCredentialException e) { }
            });
        refresh.run();
    }
    private void diagnostic(String stage, Throwable error) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        String type = error == null ? "Unbekannt" : error.getClass().getSimpleName();
        if (error instanceof com.google.firebase.auth.FirebaseAuthException)
            type += " / " + ((com.google.firebase.auth.FirebaseAuthException)error).getErrorCode();
        String info = "Schritt: " + stage + "\nFehlertyp: " + type
            + "\nPaket: " + activity.getPackageName() + "\nAPK SHA-1: " + fingerprint()
            + "\n\nBitte Google-Anmeldemethode und SHA-1 in Firebase prüfen.";
        new android.app.AlertDialog.Builder(activity).setTitle("Google-Anmeldung fehlgeschlagen")
            .setMessage(info).setPositiveButton("OK", null)
            .setNeutralButton("Diagnose kopieren", (d,w) -> {
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager)activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                if (clipboard != null) clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Kláber Diagnose", info));
            }).show();
    }
    private String fingerprint() {
        try {
            android.content.pm.PackageManager pm = activity.getPackageManager();
            android.content.pm.Signature[] signatures;
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                android.content.pm.PackageInfo info = pm.getPackageInfo(activity.getPackageName(), android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                signatures = info.signingInfo.getApkContentsSigners();
            } else {
                signatures = pm.getPackageInfo(activity.getPackageName(), android.content.pm.PackageManager.GET_SIGNATURES).signatures;
            }
            byte[] hash = java.security.MessageDigest.getInstance("SHA-1").digest(signatures[0].toByteArray());
            StringBuilder result = new StringBuilder();
            for(byte b:hash) { if(result.length()>0)result.append(':');result.append(String.format(java.util.Locale.ROOT,"%02X",b & 255)); }
            return result.toString();
        } catch(Exception e) { return "Nicht ermittelbar"; }
    }
    private void message(String text) { Toast.makeText(activity, text, Toast.LENGTH_LONG).show(); }
}
