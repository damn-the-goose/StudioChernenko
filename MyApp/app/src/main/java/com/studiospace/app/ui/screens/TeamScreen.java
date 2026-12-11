package com.studiospace.app.ui.screens;

import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Команда: дизайнеры и заказчики, создание и редактирование профилей. */
public final class TeamScreen {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ru"));

    private final ScreenHost host;
    private final UiKit ui;

    public TeamScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        if (!host.admin()) {
            host.open("Главная");
            return;
        }
        addHeader(content);
        addTabs(content);

        String role = host.showClients() ? Roles.CLIENT : Roles.DESIGNER;
        for (int index = 0; index < host.store().users.length(); index++) {
            JSONObject person = host.store().users.optJSONObject(index);
            if (person == null || !role.equals(person.optString("role"))) continue;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = ui.dp(7);
            content.addView(memberRow(person), params);
        }
    }

    private void addHeader(LinearLayout content) {
        LinearLayout header = ui.row();
        ui.weight(header, ui.label("Команда", 26, ui.ink(), true));
        ImageView plus = new ImageView(header.getContext());
        plus.setImageResource(R.drawable.ic_plus);
        plus.setImageTintList(android.content.res.ColorStateList.valueOf(ui.ink()));
        plus.setBackgroundResource(R.drawable.bg_icon_btn);
        plus.setPadding(ui.dp(11), ui.dp(11), ui.dp(11), ui.dp(11));
        plus.setContentDescription(host.showClients() ? "Добавить заказчика" : "Добавить дизайнера");
        plus.setClickable(true);
        plus.setFocusable(true);
        plus.setOnClickListener(v -> {
            if (host.showClients()) host.createClient();
            else host.createDesigner();
        });
        header.addView(plus, new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)));
        ui.add(content, header, 14);
    }

    private void addTabs(LinearLayout content) {
        LinearLayout tabs = ui.row();
        tabs.setBackgroundResource(R.drawable.bg_segment);
        tabs.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        ui.weight(tabs, ui.segment("Дизайнеры", !host.showClients(), () -> {
            host.showClients(false);
            host.render();
        }));
        ui.weight(tabs, ui.segment("Заказчики", host.showClients(), () -> {
            host.showClients(true);
            host.render();
        }));
        ui.add(content, tabs, 13);
    }

    private LinearLayout memberRow(JSONObject person) {
        LinearLayout line = ui.inflate(R.layout.item_member);
        String personName = person.optString("name");
        host.fillAvatar(person, line.findViewById(R.id.member_photo), line.findViewById(R.id.member_avatar));
        UiKit.text(line, R.id.member_name, personName);
        String specialty = person.optString("specialty");
        String address = person.optString("email");
        String metadata;
        if (host.showClients()) {
            metadata = address;
        } else {
            metadata = (specialty.isEmpty() ? Roles.DESIGNER : specialty)
                    + "  ·  В работе: " + host.workload(address);
            int complex = host.complexCount(address);
            if (complex > 0) metadata += "  ·  сложных: " + complex;
            String deadline = host.nearestDeadline(address);
            if (!deadline.isEmpty()) {
                metadata += "  ·  до " + LocalDate.parse(deadline).format(DATE);
            }
        }
        UiKit.text(line, R.id.member_metadata, metadata);
        if (!host.showClients()) {
            UiKit.text(line, R.id.member_state, person.optBoolean("enabled") ? "›" : "Отключён");
            line.setOnClickListener(v -> host.editDesigner(person));
            line.setFocusable(true);
        }
        return line;
    }
}
