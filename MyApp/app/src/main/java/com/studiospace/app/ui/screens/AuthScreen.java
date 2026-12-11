package com.studiospace.app.ui.screens;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.AccountPolicy;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.util.Locale;

/** Вход и самостоятельная регистрация (новый пользователь становится заказчиком). */
public final class AuthScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public AuthScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        View screen = ui.inflate(R.layout.screen_auth);
        ui.add(content, screen, 0);
        screen.findViewById(R.id.auth_back).setOnClickListener(v -> {
            host.showAuth(false);
            host.registering(false);
            host.render();
        });

        boolean signUp = host.registering();
        UiKit.text(screen, R.id.auth_title, signUp ? "Регистрация" : "Войти");
        UiKit.text(screen, R.id.auth_submit, signUp ? "Создать аккаунт" : "Войти");
        UiKit.text(screen, R.id.auth_toggle, signUp ? "У меня уже есть аккаунт" : "Регистрация");

        LinearLayout nameGroup = screen.findViewById(R.id.auth_name_group);
        EditText fullName = signUp ? ui.field(nameGroup, "Имя и фамилия", "") : null;
        EditText login = screen.findViewById(R.id.auth_email);
        EditText password = screen.findViewById(R.id.auth_password);
        ui.passwordToggle(password, false);

        screen.findViewById(R.id.auth_submit).setOnClickListener(v ->
                submit(signUp, fullName, login, password));
        screen.findViewById(R.id.auth_toggle).setOnClickListener(v -> {
            host.registering(!signUp);
            host.render();
        });

        View demo = screen.findViewById(R.id.auth_demo);
        demo.setVisibility(signUp ? View.GONE : View.VISIBLE);
        demo.setOnClickListener(v -> host.demo());
    }

    private void submit(boolean signUp, EditText fullName, EditText login, EditText password) {
        String address = UiKit.value(login).toLowerCase(Locale.ROOT);
        if (signUp) {
            if (!valid(fullName, login, password)) return;
            JSONObject account = host.store().addUser(UiKit.value(fullName), address,
                    UiKit.value(password), Roles.CLIENT);
            host.store().save();
            host.completeLogin(account);
            return;
        }
        JSONObject account = host.store().signIn(address, UiKit.value(password));
        if (account == null) {
            password.setError("Проверьте email и пароль");
            return;
        }
        host.completeLogin(account);
    }

    private boolean valid(EditText names, EditText login, EditText password) {
        String address = UiKit.value(login).toLowerCase(Locale.ROOT);
        if (!AccountPolicy.validName(UiKit.value(names))) {
            names.setError("Введите имя");
            return false;
        }
        if (!AccountPolicy.validEmail(address)) {
            login.setError("Введите email");
            return false;
        }
        if (StudioStore.find(host.store().users, "email", address) != null) {
            login.setError("Адрес уже используется");
            return false;
        }
        if (!AccountPolicy.validPassword(UiKit.value(password))) {
            password.setError("Минимум 8 символов");
            return false;
        }
        return true;
    }
}
