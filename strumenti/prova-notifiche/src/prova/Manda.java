package prova;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.content.Intent;
import android.os.Bundle;

/**
 * App finta per provare il filtro: manda una notifica del tipo chiesto.
 * adb shell am start -n PACCHETTO/prova.Manda --es tipo promo --ei id 1 --es titolo "..." --es testo "..."
 */
public class Manda extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        String tipo = i.getStringExtra("tipo");
        if (tipo == null) tipo = "promo";
        int id = i.getIntExtra("id", tipo.hashCode());
        String titolo = i.getStringExtra("titolo");
        String testo = i.getStringExtra("testo");
        if (titolo == null) titolo = "Titolo finto " + tipo;
        if (testo == null) testo = "Testo finto " + tipo;

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (tipo.equals("togli")) {
            nm.cancelAll();
            finish();
            return;
        }
        boolean forte = i.getBooleanExtra("forte", true);
        String canale = forte ? "forte" : "piano";
        nm.createNotificationChannel(new NotificationChannel(canale, forte ? "Avvisi forti" : "Avvisi piano",
                forte ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_LOW));
        PendingIntent apre = PendingIntent.getActivity(this, 0, new Intent(this, Manda.class).putExtra("tipo", "niente"),
                PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder n = new Notification.Builder(this, canale)
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(titolo).setContentText(testo).setContentIntent(apre).setAutoCancel(true);
        String gruppo = i.getStringExtra("gruppo");
        if (gruppo != null) n.setGroup(gruppo);
        switch (tipo) {
            case "niente": finish(); return;
            case "promo": n.setCategory(Notification.CATEGORY_PROMO); break;
            case "senza": break;
            case "social": n.setCategory(Notification.CATEGORY_SOCIAL); break;
            case "email": n.setCategory(Notification.CATEGORY_EMAIL); break;
            case "msg": n.setCategory(Notification.CATEGORY_MESSAGE); break;
            case "chiamata": n.setCategory(Notification.CATEGORY_CALL); break;
            case "persa": n.setCategory(Notification.CATEGORY_MISSED_CALL); break;
            case "sveglia": n.setCategory(Notification.CATEGORY_ALARM); break;
            case "promemoria": n.setCategory(Notification.CATEGORY_REMINDER); break;
            case "errore": n.setCategory(Notification.CATEGORY_ERROR); break;
            case "sistema": n.setCategory(Notification.CATEGORY_SYSTEM); break;
            case "incorso": n.setOngoing(true).setAutoCancel(false); break;
            case "sommario": n.setGroupSummary(true); break;
            case "chat":
                Person lei = new Person.Builder().setName("Persona Finta").build();
                n.setStyle(new Notification.MessagingStyle(new Person.Builder().setName("Io").build())
                        .addMessage(testo, System.currentTimeMillis(), lei));
                break;
            default: break;
        }
        nm.notify(id, n.build());
        finish();
    }
}
