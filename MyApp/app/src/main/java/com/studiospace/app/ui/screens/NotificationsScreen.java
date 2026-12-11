package com.studiospace.app.ui.screens;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Внутренняя лента событий по заказам. */
public final class NotificationsScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public NotificationsScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        ui.heading(content, "Уведомления");
        if (!host.user().optBoolean("notifications")) {
            ui.note(content, "Уведомления отключены в профиле");
            return;
        }
        List<JSONObject> events = new ArrayList<>();
        for (int index = 0; index < host.store().events.length(); index++) {
            events.add(host.store().events.optJSONObject(index));
        }
        Collections.reverse(events);

        int shown = 0;
        for (JSONObject event : events) {
            JSONObject order = StudioStore.find(host.store().orders, "id", event.optString("order"));
            if (!host.current(order)) continue;
            if (!host.admin() && !host.owner(order) && !host.assigned(order)) continue;
            content.addView(eventRow(event, order), rowParams());
            if (++shown == 50) break;
        }
        if (shown == 0) ui.note(content, "Новых событий пока нет");
    }

    private LinearLayout.LayoutParams rowParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = ui.dp(7);
        return params;
    }

    private View eventRow(JSONObject event, JSONObject order) {
        LinearLayout line = ui.inflate(R.layout.item_notification);
        int[] tones = {R.color.accent, R.color.event_amber, R.color.event_purple, R.color.event_teal};
        int tone = tones[Math.floorMod(event.optString("label").hashCode(), tones.length)];
        View dot = line.findViewById(R.id.event_dot);
        dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(line.getContext().getColor(tone)));
        UiKit.text(line, R.id.event_title, event.optString("label"));
        UiKit.text(line, R.id.event_order, order.optString("title"));
        UiKit.text(line, R.id.event_time, host.timestamp(event));
        line.setOnClickListener(v -> host.task(order));
        return line;
    }
}
