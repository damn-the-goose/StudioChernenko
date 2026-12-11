package com.studiospace.app.ui.screens;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.studiospace.app.R;
import com.studiospace.app.ui.NanoFieldView;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

/** Приветственный экран до входа. */
public final class WelcomeScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public WelcomeScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        FrameLayout root = new FrameLayout(ui.context());
        content.addView(root, new LinearLayout.LayoutParams(-1, -1));

        NanoFieldView field = new NanoFieldView(ui.context());
        field.setId(R.id.nano_field);
        root.addView(field, new FrameLayout.LayoutParams(-1, -1));

        View welcome = ui.inflate(R.layout.screen_welcome);
        root.addView(welcome, new FrameLayout.LayoutParams(-1, -1));
        welcome.findViewById(R.id.welcome_login).setOnClickListener(v -> {
            host.registering(false);
            host.showAuth(true);
            host.render();
        });
        welcome.findViewById(R.id.welcome_register).setOnClickListener(v -> {
            host.registering(true);
            host.showAuth(true);
            host.render();
        });
        welcome.findViewById(R.id.welcome_demo).setOnClickListener(v -> host.demo());
    }
}
