package prova;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Bundle;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Installa un APK come farebbe un negozio o un gestore di file: con una sessione, dichiarando da dove viene.
 * am start -n it.ortix.prova.installa/prova.Installa --es file nome.apk --ei fonte 3
 * Il file sta nella cartella privata dell'app; fonte: 0 non detta, 2 negozio, 3 file locale, 4 file scaricato.
 */
public class Installa extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); fai(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); fai(i); }

    private void fai(Intent i) {
        try {
            if (i.hasExtra(PackageInstaller.EXTRA_STATUS)) {
                int stato = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -99);
                Log.i("Installa", "stato " + stato + " " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                if (stato == PackageInstaller.STATUS_PENDING_USER_ACTION) startActivity((Intent) i.getParcelableExtra(Intent.EXTRA_INTENT));
                return;
            }
            String nome = i.getStringExtra("file");
            if (nome == null) return;
            int fonte = i.getIntExtra("fonte", -1);
            PackageInstaller pi = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            if (fonte >= 0) p.setPackageSource(fonte);
            int id = pi.createSession(p);
            PackageInstaller.Session s = pi.openSession(id);
            File f = new File(getFilesDir(), nome);
            try (InputStream in = new FileInputStream(f); OutputStream out = s.openWrite("apk", 0, f.length())) {
                byte[] pezzo = new byte[65536];
                for (int n; (n = in.read(pezzo)) > 0; ) out.write(pezzo, 0, n);
                s.fsync(out);
            }
            Intent torna = new Intent(this, Installa.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            s.commit(PendingIntent.getActivity(this, id, torna, PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
            Log.i("Installa", "sessione " + id + " fonte " + fonte);
        } catch (Exception e) {
            Log.e("Installa", "errore", e);
        }
    }
}
