package com.studiospace.app.ui.screens;

import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.notify.ReminderScheduler;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import static com.studiospace.app.data.StudioStore.put;

/** Профиль: данные, аватар, тема и напоминания. */
public final class ProfileScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public ProfileScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        ui.heading(content, "Профиль");
        addHeader(content);

        EditText names = ui.field(content, "Имя и фамилия", host.user().optString("name"));
        EditText contact = ui.field(content, "Контактные данные", host.user().optString("contact"));
        String key = Roles.CLIENT.equals(host.role()) ? "organization" : "specialty";
        EditText info = ui.field(content, Roles.CLIENT.equals(host.role()) ? "Организация" : "Специализация",
                host.user().optString(key));

        ui.check(content, "Уведомления в приложении", host.user().optBoolean("notifications"), enabled -> {
            put(host.user(), "notifications", enabled);
            host.store().save();
        });
        addReminderToggle(content);

        View theme = ui.inflate(R.layout.item_setting);
        UiKit.text(theme, R.id.setting_value, host.themeName());
        theme.setOnClickListener(host::themeMenu);
        ui.add(content, theme, 6);

        ui.action(content, "Сменить пароль", false, host::changePassword);
        ui.action(content, "Сохранить профиль", true, () -> save(names, contact, info, key));
        ui.action(content, "Выйти из аккаунта", false, host::logout);
    }

    private void addHeader(LinearLayout content) {
        LinearLayout summary = ui.card(content, R.drawable.bg_card);
        View head = ui.inflate(R.layout.header_profile);
        summary.addView(head);
        UiKit.text(head, R.id.profile_name, host.user().optString("name"));
        UiKit.text(head, R.id.profile_meta, host.role() + "\n" + host.email());
        host.fillAvatar(host.user(), head.findViewById(R.id.profile_photo), head.findViewById(R.id.profile_initial));
        head.findViewById(R.id.profile_change).setOnClickListener(v -> host.avatarViewer());
        head.findViewById(R.id.profile_photo).setOnClickListener(v -> host.avatarViewer());
    }

    private void addReminderToggle(LinearLayout content) {
        ui.check(content, "Напоминания о дедлайнах", host.user().optBoolean("reminders", true), enabled -> {
            put(host.user(), "reminders", enabled);
            host.store().save();
            if (enabled) {
                host.ensureNotificationPermission();
                ReminderScheduler.schedule(content.getContext());
            } else {
                ReminderScheduler.cancel(content.getContext());
            }
        });
    }

    private void save(EditText names, EditText contact, EditText info, String key) {
        if (UiKit.value(names).isEmpty()) {
            names.setError("Введите имя");
            return;
        }
        put(host.user(), "name", UiKit.value(names));
        put(host.user(), "contact", UiKit.value(contact));
        put(host.user(), key, UiKit.value(info));
        host.store().save();
        hideKeyboard(names);
        host.toast("Профиль сохранён");
        host.render();
    }

    private void hideKeyboard(View view) {
        InputMethodManager manager = (InputMethodManager) view.getContext()
                .getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (manager != null) manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
