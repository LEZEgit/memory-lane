package app.memorylane;

import android.app.*;
import android.content.*;
import android.net.Uri;
import java.time.LocalDate;
import java.time.ZoneId;

public final class LoanReminder extends BroadcastReceiver {
    private static final String CHANNEL = "loans";

    static void update(Context context, String key, String day) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        Intent intent = new Intent(context, LoanReminder.class).setData(Uri.parse("loan:" + key));
        PendingIntent pending = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(pending);
        notifications.cancel(key, 1);
        if (day == null) return;
        notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                "Loan reminders", NotificationManager.IMPORTANCE_DEFAULT));
        long when = LocalDate.parse(day).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
    }

    @Override public void onReceive(Context context, Intent intent) {
        try (CollectionStore store = new CollectionStore(context); android.database.Cursor loans = store.loans()) {
            while (loans.moveToNext()) {
                String key = loans.getString(0), day = loans.getString(3);
                if (day == null) continue;
                if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
                    if (!LocalDate.parse(day).isBefore(LocalDate.now())) update(context, key, day);
                } else if (intent.getData() != null && key.equals(intent.getData().getSchemeSpecificPart())
                        && !LocalDate.parse(day).isAfter(LocalDate.now())) {
                    PendingIntent open = PendingIntent.getActivity(context, 0,
                            new Intent(context, CollectionActivity.class).putExtra("loans", true),
                            PendingIntent.FLAG_IMMUTABLE);
                    NotificationManager manager = context.getSystemService(NotificationManager.class);
                    if (manager.areNotificationsEnabled()) manager.notify(key, 1,
                            new Notification.Builder(context, CHANNEL)
                                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                                    .setContentTitle("Loan reminder")
                                    .setContentText("Tap to check your outstanding loans.")
                                    .setContentIntent(open).setAutoCancel(true).build());
                }
            }
        }
    }
}
