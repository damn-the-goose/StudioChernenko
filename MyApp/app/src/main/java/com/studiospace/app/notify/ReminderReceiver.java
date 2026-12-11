package com.studiospace.app.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Будильник ежедневной проверки дедлайнов. */
public final class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReminderScheduler.schedule(context);
            return;
        }
        ReminderChecker.run(context, true);
    }
}
