package com.studiospace.app;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;

import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.window.OnBackInvokedDispatcher;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.AccountPolicy;
import com.studiospace.app.domain.Catalog;
import com.studiospace.app.domain.OrderRules;
import com.studiospace.app.domain.Passwords;
import com.studiospace.app.notify.ReminderChecker;
import com.studiospace.app.notify.ReminderScheduler;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;
import com.studiospace.app.ui.NanoFieldView;
import com.studiospace.app.ui.screens.AnalyticsScreen;
import com.studiospace.app.ui.screens.AuthScreen;
import com.studiospace.app.ui.screens.CalendarScreen;
import com.studiospace.app.ui.screens.DashboardScreen;
import com.studiospace.app.ui.screens.NotificationsScreen;
import com.studiospace.app.ui.screens.OrderDetailScreen;
import com.studiospace.app.ui.screens.OrderFormScreen;
import com.studiospace.app.ui.screens.PayoutsScreen;
import com.studiospace.app.ui.screens.ProfileScreen;
import com.studiospace.app.ui.screens.TasksScreen;
import com.studiospace.app.ui.screens.TeamScreen;
import com.studiospace.app.ui.screens.WelcomeScreen;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static com.studiospace.app.data.StudioStore.*;

public final class MainActivity extends Activity implements ScreenHost {
    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", RU);
    private static final String[] CATEGORIES = Catalog.CATEGORIES;
    private static final String[] PRIORITIES = Catalog.PRIORITIES;
    private StudioStore store;
    private JSONObject user;
    private LinearLayout content, navItems;
    private View root, navigation, navPill;
    private int navIndex;
    private float navUnit;
    private boolean navJump;
    private String page = "Главная", selectedOrder = "", query = "", filter = "Все", categoryFilter = "Все";
    private boolean deadlineSort = true, calendarMine, overdueOnly, showAuth, showClients, registering;

    private LocalDate day = LocalDate.now();
    private int calendarMode;
    private int ink, muted, accent;
    private UiKit kit;
    private String attachmentOrder, lastScreen;
    private android.net.Uri cameraUri;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(themed(base));
    }
    private static Context themed(Context base) {
        int mode = base.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).getInt("theme", -1);
        if (mode < 0) return base;
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (mode == 1 ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return base.createConfigurationContext(configuration);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        store = new StudioStore(this);
        user = find(store.users, "email", getPreferences(0).getString("session", ""));
        if (user != null && !user.optBoolean("enabled")) user = null;
        if (user != null) {
            if (user.optBoolean("reminders", true)) {
                ReminderScheduler.schedule(this);
                ReminderScheduler.ensureChannel(this);
                checkRemindersNow();
            } else {
                ReminderScheduler.cancel(this);
            }
        }
        if (state != null) {
            page = state.getString("page", "Главная");
            selectedOrder = state.getString("order", "");
            attachmentOrder = state.getString("attachment");
            showAuth = state.getBoolean("showAuth");
            registering = state.getBoolean("registering");
        }
        ink = getColor(R.color.ink);
        muted = getColor(R.color.muted);
        accent = getColor(R.color.accent);
        kit = new UiKit(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("page", page);
        state.putString("order", selectedOrder);
        state.putString("attachment", attachmentOrder);
        state.putBoolean("showAuth", showAuth);
        state.putBoolean("registering", registering);
        super.onSaveInstanceState(state);
    }

    private int dp(int value) { return kit.dp(value); }
    private float enterX, dragDownX, dragDownY;
    private long dragDownAt;
    private boolean dragging, barDrag;
    private View pageView;
    private void enter(View view) {
        view.setAlpha(0f);
        view.setTranslationX(enterX);
        view.setTranslationY(enterX == 0 ? dp(12) : 0);
        view.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(200)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (user == null && !showAuth) {
            View field = findViewById(R.id.nano_field);
            if (field instanceof NanoFieldView) ((NanoFieldView) field).pointer(event.getX(), event.getY());
        }
        if (user != null && tabPages().contains(page)) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragDownX = event.getX();
                    dragDownY = event.getY();
                    dragDownAt = event.getEventTime();
                    dragging = false;
                    pageView = findViewById(R.id.studio_scroll);
                    barDrag = overNavigation(event.getRawY());
                    break;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - dragDownX, dy = event.getY() - dragDownY;
                    if (!dragging && Math.abs(dx) > dp(16) && Math.abs(dx) > Math.abs(dy) * 1.3f) {
                        dragging = true;
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                    }
                    if (dragging) {
                        if (barDrag) moveBar(event.getRawX()); else moveDrag(dx);
                        return true;
                    }
                    break;
                }
                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        float dx = event.getX() - dragDownX;
                        float velocity = dx / Math.max(1, event.getEventTime() - dragDownAt) * 1000f;
                        dragging = false;
                        if (barDrag) releaseBar(event.getRawX()); else releaseDrag(dx, velocity);
                        barDrag = false;
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:
                    if (dragging) { dragging = false; barDrag = false; settleDrag(); return true; }
                    break;
            }
        }
        return super.dispatchTouchEvent(event);
    }
    private List<String> tabPages() {
        if (admin()) {
            return Arrays.asList("Главная", "Календарь", "Задачи", "Команда", "Выплаты", "Профиль");
        }
        if (DESIGNER.equals(role())) {
            return Arrays.asList("Главная", "Календарь", "Задачи", "Выплаты", "Уведомления", "Профиль");
        }
        return Arrays.asList("Главная", "Календарь", "Задачи", "Уведомления", "Профиль");
    }
    private boolean atEdge(int delta) {
        List<String> tabs = tabPages();
        int next = tabs.indexOf(page) + delta;
        return next < 0 || next >= tabs.size();
    }
    private boolean overNavigation(float rawY) {
        if (navigation == null || navigation.getVisibility() != View.VISIBLE) return false;
        int[] location = new int[2];
        navigation.getLocationOnScreen(location);
        return rawY >= location[1] && rawY <= location[1] + navigation.getHeight();
    }
    private void moveBar(float rawX) {
        if (navPill == null || navUnit <= 0) return;
        int[] location = new int[2];
        navigation.getLocationOnScreen(location);
        float left = navItems.getLeft();
        float max = left + navUnit * (tabPages().size() - 1);
        float x = Math.max(left, Math.min(max, rawX - location[0] - navUnit / 2f));
        navPill.setX(x);
    }
    private void releaseBar(float rawX) {
        if (navPill == null || navUnit <= 0) return;
        int[] location = new int[2];
        navigation.getLocationOnScreen(location);
        int index = Math.round((rawX - location[0] - navUnit / 2f) / navUnit);
        index = Math.max(0, Math.min(tabPages().size() - 1, index));
        int current = tabPages().indexOf(page);
        if (index == current) { settleDrag(); return; }
        enterX = index > current ? dp(56) : -dp(56);
        navJump = true;
        page = tabPages().get(index);
        render();
    }
    private void moveDrag(float dx) {
        float width = Math.max(1, pageView.getWidth());
        float shift = atEdge(dx < 0 ? 1 : -1) ? dx * 0.25f : dx;
        pageView.setTranslationX(shift);
        pageView.setAlpha(1f - Math.min(0.4f, Math.abs(shift) / width * 0.6f));
        int index = tabPages().indexOf(page);
        if (navPill != null && navUnit > 0) {
            float left = navItems.getLeft();
            float x = left + (index - dx / width) * navUnit;
            navPill.setX(Math.max(left, Math.min(left + navUnit * (tabPages().size() - 1), x)));
        }
    }
    private void releaseDrag(float dx, float velocity) {
        int delta = dx < 0 ? 1 : -1;
        float width = Math.max(1, pageView.getWidth());
        boolean commit = !atEdge(delta) && (Math.abs(dx) > width * 0.25f || Math.abs(velocity) > dp(650));
        if (!commit) { settleDrag(); return; }
        navJump = true;
        pageView.animate().translationX(delta > 0 ? -width : width).alpha(0.2f).setDuration(170)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(() -> {
                    enterX = delta > 0 ? dp(56) : -dp(56);
                    page = tabPages().get(tabPages().indexOf(page) + delta);
                    render();
                }).start();
    }
    private void settleDrag() {
        if (pageView != null) {
            pageView.animate().translationX(0f).alpha(1f).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
        int index = tabPages().indexOf(page);
        if (navPill != null && navUnit > 0 && index >= 0) {
            navPill.animate().x(navItems.getLeft() + index * navUnit).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }
    private <T extends View> T inflate(int layout) { return kit.inflate(layout); }
    private static void text(View root, int id, String value) { UiKit.text(root, id, value); }
    private LinearLayout column() { return kit.column(); }
    private LinearLayout row() { return kit.row(); }
    private TextView label(String value, int size, int tint, boolean bold) { return kit.label(value, size, tint, bold); }
    private void add(LinearLayout parent, View element, int gap) { kit.add(parent, element, gap); }
    private void weight(LinearLayout row, View element) { kit.weight(row, element); }
    @Override public StudioStore store() {
        return store;
    }

    @Override public JSONObject user() {
        return user;
    }

    @Override public UiKit ui() {
        return kit;
    }

    public String query() {
        return query;
    }

    public void query(String value) {
        query = value;
    }

    public String filter() {
        return filter;
    }

    public void filter(String value) {
        filter = value;
    }

    public String categoryFilter() {
        return categoryFilter;
    }

    public void categoryFilter(String value) {
        categoryFilter = value;
    }

    public boolean deadlineSort() {
        return deadlineSort;
    }

    public void deadlineSort(boolean value) {
        deadlineSort = value;
    }

    public LocalDate day() {
        return day;
    }

    public void day(LocalDate value) {
        day = value;
    }

    public int calendarMode() {
        return calendarMode;
    }

    public void calendarMode(int value) {
        calendarMode = value;
    }

    public boolean calendarMine() {
        return calendarMine;
    }

    public void calendarMine(boolean value) {
        calendarMine = value;
    }

    public boolean overdueOnly() {
        return overdueOnly;
    }

    public void overdueOnly(boolean value) {
        overdueOnly = value;
    }

    public boolean showClients() {
        return showClients;
    }

    public void showClients(boolean value) {
        showClients = value;
    }

    public String selectedOrder() {
        return selectedOrder;
    }

    public void selectedOrder(String value) {
        selectedOrder = value;
    }

    public boolean showAuth() {
        return showAuth;
    }

    public void showAuth(boolean value) {
        showAuth = value;
    }

    public boolean registering() {
        return registering;
    }

    public void registering(boolean value) {
        registering = value;
    }

    @Override public void completeLogin(JSONObject account) {
        user = account;
        if (account.optBoolean("mustChangePassword")) {
            passwordDialog(true);
        } else {
            loginComplete();
        }
    }

    private void checkRemindersNow() {
        String today = LocalDate.now().toString();
        if (java.time.LocalTime.now().getHour() < 9) return;
        if (today.equals(getPreferences(0).getString("reminderShown", ""))) return;
        if (ReminderChecker.run(this, true)) {
            getPreferences(0).edit().putString("reminderShown", today).apply();
        }
    }

    @Override public void createClient() {
        LinearLayout body = dialogBody();
        EditText names = field(body, "Имя и фамилия", "");
        EditText email = field(body, "Email", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password = field(body, "Временный пароль", Passwords.temporary(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        kit.passwordToggle(password, true);
        AlertDialog dialog = new AlertDialog.Builder(this, R.style.StudioDialog)
                .setTitle("Новый заказчик").setView(body)
                .setNegativeButton("Отмена", null).setPositiveButton("Добавить", null).create();
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = value(email).toLowerCase(Locale.ROOT);
            if (!AccountPolicy.validName(value(names))) {
                names.setError("Введите имя");
                return;
            }
            if (!AccountPolicy.validEmail(address)) {
                email.setError("Введите email");
                return;
            }
            if (find(store.users, "email", address) != null) {
                email.setError("Адрес уже используется");
                return;
            }
            String temporary = value(password);
            if (!AccountPolicy.validPassword(temporary)) {
                password.setError("Минимум 8 символов");
                return;
            }
            JSONObject person = store.addUser(value(names), address, temporary, CLIENT);
            put(person, "mustChangePassword", true);
            store.save();
            dialog.dismiss();
            showCredentials(value(names), address, temporary);
        }));
        dialog.show();
    }

    private void showCredentials(String name, String email, String password) {
        String message = name + "\n" + email + "\nВременный пароль: " + password
                + "\n\nПередайте данные заказчику — при первом входе он сменит пароль.";
        new AlertDialog.Builder(this, R.style.StudioDialog)
                .setTitle("Заказчик создан")
                .setMessage(message)
                .setNeutralButton("Скопировать", (dialog, which) -> {
                    android.content.ClipboardManager clipboard =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Данные входа",
                            email + " / " + password));
                    toast("Скопировано");
                })
                .setPositiveButton("Готово", null)
                .show();
    }

    @Override public void changePassword() {
        passwordDialog(false);
    }

    private void passwordDialog(boolean required) {
        LinearLayout body = dialogBody();
        EditText first = field(body, "Новый пароль", "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText second = field(body, "Повторите пароль", "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        kit.passwordToggle(first, false);
        kit.passwordToggle(second, false);
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.StudioDialog)
                .setTitle(required ? "Смените временный пароль" : "Смена пароля")
                .setView(body)
                .setPositiveButton("Сохранить", null);
        if (required) {
            builder.setNegativeButton("Выйти", (dialog, which) -> {
                getPreferences(0).edit().remove("session").apply();
                user = null;
                render();
            });
        } else {
            builder.setNegativeButton("Отмена", null);
        }
        AlertDialog dialog = builder.create();
        dialog.setCancelable(!required);
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!AccountPolicy.validPassword(value(first))) {
                first.setError("Минимум 8 символов");
                return;
            }
            if (!value(first).equals(value(second))) {
                second.setError("Пароли не совпадают");
                return;
            }
            store.setPassword(user, value(first));
            put(user, "mustChangePassword", false);
            store.save();
            dialog.dismiss();
            toast("Пароль обновлён");
            if (required) loginComplete();
        }));
        dialog.show();
    }

    @Override public void ensureNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 201);
        }
    }

    public void logout() {
        getPreferences(0).edit().remove("session").apply();
        user = null;
        showAuth = false;
        registering = false;
        render();
    }

    public String role() { return user.optString("role"); }
    public String email() { return user.optString("email"); }
    public boolean admin() { return ADMIN.equals(role()); }
    public boolean client() { return CLIENT.equals(role()); }
    private static String s(JSONObject object, String key) { return object.optString(key); }
    public String name(String address) {
        JSONObject account = find(store.users, "email", address);
        return account == null ? "Не назначен" : s(account, "name");
    }
    public boolean assigned(JSONObject order) { return email().equals(s(order, "assignee")); }
    public boolean owner(JSONObject order) { return email().equals(s(order, "client")); }
    public boolean current(JSONObject order) { return order != null && visible(order, user); }
    public boolean terminal(JSONObject order) { return OrderRules.terminal(s(order, "status")); }
    public boolean overdue(JSONObject order) {
        return OrderRules.overdue(s(order, "status"), LocalDate.parse(s(order, "due")), LocalDate.now());
    }
    public List<JSONObject> entries(JSONArray array) {
        List<JSONObject> result = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) result.add(array.optJSONObject(i));
        return result;
    }
    public List<JSONObject> orders() {
        List<JSONObject> result = entries(store.orders);
        result.removeIf(order -> !visible(order, user));
        result.sort(Comparator.comparing(order -> s(order, "due")));
        return result;
    }
    public void open(String target) { page = target; render(); }
    public void task(JSONObject order) { selectedOrder = s(order, "id"); open("Карточка"); }
    public void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    public void render() {
        String screen = user == null ? (showAuth ? (registering ? "auth-register" : "auth") : "welcome") : page;
        boolean animate = !screen.equals(lastScreen);
        lastScreen = screen;
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.studio_root);
        content = findViewById(R.id.studio_content);
        navigation = findViewById(R.id.studio_navigation);
        navItems = navigation.findViewById(R.id.nav_items);
        navPill = navigation.findViewById(R.id.nav_pill);
        navigation.setVisibility(View.GONE);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        if (user == null) {
            if (showAuth) auth(); else welcome();
            if (animate) enter(content);
            return;
        }
        if (Arrays.asList("Карточка", "Форма", "Уведомления", "Аналитика").contains(page)) backBar();
        switch (page) {
            case "Календарь": calendar(); break;
            case "Задачи": tasks(); break;
            case "Команда": team(); break;
            case "Профиль": profile(); break;
            case "Карточка": detail(); break;
            case "Форма": orderForm(); break;
            case "Уведомления": notifications(); break;
            case "Аналитика": analytics(); break;
            case "Выплаты": new PayoutsScreen(this).show(content); break;
            default: dashboard();
        }
        if (!page.equals("Форма") && !page.equals("Карточка")) nav();
        View fab = findViewById(R.id.studio_fab);
        boolean showFab = (admin() || client()) && (page.equals("Главная") || page.equals("Задачи"));
        fab.setVisibility(showFab ? View.VISIBLE : View.GONE);
        if (showFab) {
            fab.setOnClickListener(v -> { selectedOrder = ""; open("Форма"); });
            if (animate) enter(fab);
        }
        if (animate) enter(content);
        enterX = 0;
    }

    private void backBar() {
        LinearLayout bar = row();
        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setImageTintList(ColorStateList.valueOf(ink));
        back.setBackgroundResource(R.drawable.bg_row_ripple);
        back.setPadding(dp(9), dp(9), dp(9), dp(9));
        back.setContentDescription("Назад");
        back.setClickable(true);
        back.setFocusable(true);
        back.setOnClickListener(v -> open(page.equals("Карточка") || page.equals("Форма") ? "Задачи" : "Главная"));
        bar.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        add(content, bar, 10);
    }

    private void nav() {
        navigation.setVisibility(View.VISIBLE);
        navItems.removeAllViews();
        String[] titles;
        int[] icons;
        if (admin()) {
            titles = new String[]{"Главная", "Календарь", "Задачи", "Команда", "Выплаты", "Профиль"};
            icons = new int[]{R.drawable.ic_home, R.drawable.ic_calendar, R.drawable.ic_tasks,
                    R.drawable.ic_team, R.drawable.ic_payout, R.drawable.ic_profile};
        } else if (DESIGNER.equals(role())) {
            titles = new String[]{"Главная", "Календарь", "Задачи", "Выплаты", "Уведомления", "Профиль"};
            icons = new int[]{R.drawable.ic_home, R.drawable.ic_calendar, R.drawable.ic_tasks,
                    R.drawable.ic_payout, R.drawable.ic_notifications, R.drawable.ic_profile};
        } else {
            titles = new String[]{"Главная", "Календарь", "Задачи", "Уведомления", "Профиль"};
            icons = new int[]{R.drawable.ic_home, R.drawable.ic_calendar, R.drawable.ic_tasks,
                    R.drawable.ic_notifications, R.drawable.ic_profile};
        }
        for (int i = 0; i < titles.length; i++) {
            String target = titles[i];
            boolean active = target.equals(page);
            LinearLayout tab = (LinearLayout) getLayoutInflater().inflate(R.layout.item_navigation, navItems, false);
            ImageView icon = tab.findViewById(R.id.nav_icon);
            icon.setImageResource(icons[i]);
            icon.setColorFilter(active ? accent : muted);
            icon.setScaleX(active ? 1f : 0.9f);
            icon.setScaleY(active ? 1f : 0.9f);
            TextView caption = tab.findViewById(R.id.nav_caption);
            caption.setText(target);
            caption.setTextColor(active ? accent : muted);
            caption.setTextSize(active ? 9f : 8.4f);
            if (active) caption.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            tab.setContentDescription(target);
            tab.setSelected(active);
            tab.setOnClickListener(v -> open(target));
            tab.setFocusable(true);
            navItems.addView(tab);
        }
        final int target = Math.max(0, tabPages().indexOf(page));
        final int from = navIndex;
        navIndex = target;
        navigation.post(() -> {
            navUnit = navItems.getWidth() / (float) titles.length;
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(Math.round(navUnit),
                    FrameLayout.LayoutParams.MATCH_PARENT);
            navPill.setLayoutParams(params);
            float origin = navItems.getLeft();
            float end = origin + target * navUnit;
            if (navJump || from == target) {
                navPill.setX(end);
            } else {
                navPill.setX(origin + from * navUnit);
                navPill.animate().x(end).setDuration(230).setInterpolator(new DecelerateInterpolator()).start();
            }
            navJump = false;
        });
    }

    private EditText field(LinearLayout parent, String title, String initial, int type) {
        return kit.field(parent, title, initial, type);
    }

    private EditText field(LinearLayout parent, String title, String initial) {
        return kit.field(parent, title, initial);
    }
    private String value(EditText field) { return field.getText().toString().trim(); }
    private String value(Spinner spinner) { return spinner.getSelectedItem().toString(); }
    public Spinner dropdown(LinearLayout parent, String title, String[] choices, String selected) {
        add(parent, label(title, 13, ink, true), 4);
        View box = inflate(R.layout.item_dropdown);
        Spinner spinner = box.findViewById(R.id.dropdown_spinner);
        add(parent, box, 12);
        configureSpinner(spinner, choices, selected);
        return spinner;
    }
    public void configureSpinner(Spinner spinner, String[] choices, String selected) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.item_dropdown_option, choices) {
            @Override public View getView(int position, View view, android.view.ViewGroup group) {
                TextView text = inflate(R.layout.item_dropdown_label);
                text.setText(getItem(position));
                return text;
            }
        };
        spinner.setPopupBackgroundResource(R.drawable.bg_dropdown_popup);
        spinner.setAdapter(adapter);
        spinner.setSelection(Math.max(0, Arrays.asList(choices).indexOf(selected)));
    }

    private void welcome() {
        new WelcomeScreen(this).show(content);
    }

    private void auth() {
        new AuthScreen(this).show(content);
    }
    private boolean validAccount(EditText names, EditText login, EditText pass) {
        if (!AccountPolicy.validName(value(names))) { names.setError("Введите имя"); return false; }
        String address = value(login).toLowerCase(Locale.ROOT);
        if (!AccountPolicy.validEmail(address)) { login.setError("Введите email"); return false; }
        if (find(store.users, "email", address) != null) { login.setError("Адрес уже используется"); return false; }
        if (!AccountPolicy.validPassword(value(pass))) { pass.setError("Минимум 8 символов"); return false; }
        return true;
    }
    public void demo() {
        String[] addresses = {"admin@studio.demo", "design@studio.demo", "client@studio.demo"};
        new AlertDialog.Builder(this, R.style.StudioDialog).setTitle("Войти как")
                .setItems(new String[]{ADMIN, DESIGNER, CLIENT}, (dialog, index) -> {
                    user = store.signIn(addresses[index], "Studio123");
                    if (user == null) toast("Аккаунт недоступен"); else loginComplete();
                }).show();
    }
    public void loginComplete() {
        registering = false;
        getPreferences(0).edit().putString("session", email()).apply();
        query = "";
        filter = categoryFilter = "Все";
        if (user.optBoolean("reminders", true)) ReminderScheduler.schedule(this);
        open("Главная");
    }
    private void dashboard() {
        new DashboardScreen(this).show(content);
    }
    public void metricRow(String first, long one, String second, long two) {
        LinearLayout line = row();
        metric(line, first, one, first.equals("Горит дедлайн") ? getColor(R.color.overdue) : accent);
        View gap = new View(this);
        line.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        metric(line, second, two, second.equals("Готово") ? getColor(R.color.done) : accent);
        add(content, line, 10);
    }
    private void metric(LinearLayout line, String title, long number, int indicator) {
        View metric = getLayoutInflater().inflate(R.layout.item_metric, line, false);
        text(metric, R.id.metric_number, String.valueOf(number));
        text(metric, R.id.metric_title, title);
        View dot = metric.findViewById(R.id.metric_dot);
        dot.setBackgroundTintList(ColorStateList.valueOf(indicator));
        line.addView(metric);
    }
    public void taskCard(LinearLayout parent, JSONObject order) {
        View line = inflate(R.layout.item_task);
        int[] tiles = {R.drawable.studio_tile_0, R.drawable.studio_tile_1,
                R.drawable.studio_tile_2, R.drawable.studio_tile_3};
        int variant = Math.floorMod(s(order, "title").hashCode(), tiles.length);
        ((ImageView) line.findViewById(R.id.task_thumbnail)).setImageResource(tiles[variant]);
        text(line, R.id.task_title, s(order, "title"));
        String status = s(order, "status");
        text(line, R.id.task_metadata, LocalDate.parse(s(order, "due")).format(DATE) + "  ·  " + status);
        int color = overdue(order) ? R.color.overdue : DONE.equals(status) ? R.color.done
                : REVIEW.equals(status) ? R.color.review : WORK.equals(status) ? R.color.accent : R.color.muted;
        View indicator = line.findViewById(R.id.task_indicator);
        indicator.setBackgroundTintList(ColorStateList.valueOf(getColor(color)));
        add(parent, line, 4);
        line.setOnClickListener(v -> task(order));
    }
    private void tasks() {
        new TasksScreen(this).show(content);
    }

    private String[] all(String[] values) {
        String[] result = new String[values.length + 1];
        result[0] = "Все";
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }
    private LinearLayout dialogBody() {
        LinearLayout body = column();
        body.setPadding(dp(22), dp(12), dp(22), dp(8));
        return body;
    }
    public void filters() {
        LinearLayout body = dialogBody();
        Spinner statuses = dropdown(body, "Статус", all(STATUSES), filter);
        Spinner categories = dropdown(body, "Категория", all(CATEGORIES), categoryFilter);
        Spinner sort = dropdown(body, "Сортировка", new String[]{"По дедлайну", "Сначала новые"}, deadlineSort ? "По дедлайну" : "Сначала новые");
        new AlertDialog.Builder(this, R.style.StudioDialog).setTitle("Фильтры").setView(body)
                .setPositiveButton("Применить", (d, w) -> {
                    filter = value(statuses); categoryFilter = value(categories);
                    deadlineSort = sort.getSelectedItemPosition() == 0; render();
                }).setNeutralButton("Сбросить", (d, w) -> { filter = categoryFilter = "Все"; deadlineSort = true; render(); })
                .setNegativeButton("Отмена", null).show();
    }
    private void calendar() {
        new CalendarScreen(this).show(content);
    }
    private void orderForm() {
        new OrderFormScreen(this).show(content);
    }
    public void chooseDate(LocalDate initial, java.util.function.Consumer<LocalDate> selected) {
        new DatePickerDialog(this, R.style.StudioDialog, (picker, year, month, date) -> selected.accept(LocalDate.of(year, month + 1, date)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }
    private void detail() {
        new OrderDetailScreen(this).show(content);
    }
    public void transition(JSONObject order, String status, String assignee, String message) {
        store.change(order, status, assignee, email(), message);
        store.save();
        task(order);
    }
    public String timestamp(JSONObject event) {
        return java.time.Instant.ofEpochMilli(event.optLong("time")).atZone(java.time.ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", RU));
    }
    public void comment(JSONObject order, String purpose) {
        LinearLayout body = dialogBody();
        String title = purpose == null ? "Комментарий" : REVIEW.equals(purpose) ? "Что было сделано?"
                : REVISIONS.equals(purpose) ? "Что нужно исправить?" : "Почему нужно перенести срок?";
        EditText text = field(body, title, "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        CheckBox internal = inflate(R.layout.item_checkbox);
        internal.setText("Только для команды");
        if (purpose == null && !client()) add(body, internal, 0);
        AlertDialog dialog = new AlertDialog.Builder(this, R.style.StudioDialog).setTitle(title).setView(body)
                .setNegativeButton("Отмена", null).setPositiveButton("Отправить", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (value(text).isEmpty()) { text.setError("Добавьте текст"); return; }
            array(order, "comments").put(item("actor", email(), "text", value(text), "internal", internal.isChecked()));
            if (REVIEW.equals(purpose) || REVISIONS.equals(purpose)) {
                store.change(order, purpose, s(order, "assignee"), email(), REVIEW.equals(purpose) ? "Результат отправлен" : "Запрошены правки");
            } else if (!internal.isChecked()) {
                store.record(order, email(), purpose == null ? "Новый комментарий" : "Запрошен перенос срока");
            }
            store.save();
            dialog.dismiss();
            task(order);
        }));
        dialog.show();
    }
    public void selectDesigner(JSONObject order, boolean offer) {
        List<JSONObject> candidates = entries(store.users);
        candidates.removeIf(person -> !person.optBoolean("enabled") || (!DESIGNER.equals(s(person, "role")) && !(admin() && email().equals(s(person, "email")))));
        String[] labels = candidates.stream().map(person -> s(person, "name") + (admin()
                ? "  ·  В работе: " + workload(s(person, "email")) : "")).toArray(String[]::new);
        if (labels.length == 0) { toast("Нет доступных дизайнеров"); return; }
        new AlertDialog.Builder(this, R.style.StudioDialog).setTitle(offer ? "Предложить заказ" : "Назначить дизайнера")
                .setItems(labels, (dialog, index) -> {
                    JSONObject person = candidates.get(index);
                    transition(order, offer ? OFFER : WORK, s(person, "email"),
                            (offer ? "Заказ предложен: " : "Назначен дизайнер: ") + s(person, "name"));
                }).setNegativeButton("Отмена", null).show();
    }
    public long workload(String address) {
        return entries(store.orders).stream().filter(order -> address.equals(s(order, "assignee"))
                && !terminal(order) && !OFFER.equals(s(order, "status"))).count();
    }

    public int complexCount(String address) {
        return (int) entries(store.orders).stream().filter(order -> address.equals(s(order, "assignee"))
                && !terminal(order) && order.optBoolean("complex")).count();
    }

    public String nearestDeadline(String address) {
        return entries(store.orders).stream().filter(order -> address.equals(s(order, "assignee"))
                        && !terminal(order) && !OFFER.equals(s(order, "status")))
                .map(order -> s(order, "due")).min(String::compareTo).orElse("");
    }
    public void fillAvatar(JSONObject person, ImageView photo, TextView letter) {
        android.graphics.Bitmap bitmap = loadAvatar(s(person, "avatar"));
        String personName = s(person, "name");
        if (bitmap != null) {
            photo.setImageBitmap(bitmap);
            photo.setVisibility(View.VISIBLE);
            letter.setVisibility(View.INVISIBLE);
        } else {
            photo.setImageDrawable(null);
            photo.setVisibility(View.VISIBLE);
            letter.setText(personName.isEmpty() ? "?" : personName.substring(0, 1).toUpperCase(RU));
            letter.setVisibility(View.VISIBLE);
        }
    }
    private android.graphics.Bitmap loadAvatar(String path) {
        if (path == null || path.isEmpty()) return null;
        java.io.File file = new java.io.File(path);
        if (!file.exists()) return null;
        android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeFile(path, options);
        int sample = 1;
        while (options.outWidth / (sample * 2) >= 256) sample *= 2;
        options.inJustDecodeBounds = false;
        options.inSampleSize = sample;
        return android.graphics.BitmapFactory.decodeFile(path, options);
    }
    public String themeName() {
        int mode = getPreferences(0).getInt("theme", -1);
        return mode < 0 ? "Как в системе" : mode == 1 ? "Тёмная" : "Светлая";
    }
    public void themeMenu(View anchor) {
        final String[] options = {"Как в системе", "Светлая", "Тёмная"};
        final int current = getPreferences(0).getInt("theme", -1);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.item_dropdown_option, options) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                boolean active = (position == 0 ? -1 : position == 1 ? 0 : 1) == current;
                view.setTextColor(active ? accent : ink);
                view.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
                return view;
            }
        };
        ListPopupWindow popup = new ListPopupWindow(this);
        popup.setAdapter(adapter);
        popup.setAnchorView(anchor);
        popup.setModal(true);
        popup.setWidth(dp(220));
        popup.setBackgroundDrawable(getDrawable(R.drawable.bg_dropdown_popup));
        popup.setHorizontalOffset(Math.max(0, anchor.getWidth() - dp(220)));
        popup.setOnItemClickListener((parent, view, position, id) -> {
            int mode = position == 0 ? -1 : position == 1 ? 0 : 1;
            getPreferences(0).edit().putInt("theme", mode).apply();
            popup.dismiss();
            recreate();
        });
        popup.show();
    }
    public void avatarViewer() {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        View view = inflate(R.layout.dialog_avatar);
        dialog.setContentView(view);
        ImageView preview = view.findViewById(R.id.avatar_preview);
        TextView letter = view.findViewById(R.id.avatar_letter);
        String path = s(user, "avatar");
        android.graphics.Bitmap bitmap = loadAvatar(path);
        if (bitmap != null) {
            preview.setImageBitmap(bitmap);
            preview.setVisibility(View.VISIBLE);
            letter.setVisibility(View.GONE);
        } else {
            String name = s(user, "name");
            letter.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(RU));
            letter.setVisibility(View.VISIBLE);
            preview.setVisibility(View.GONE);
        }
        View remove = view.findViewById(R.id.avatar_delete);
        if (path.isEmpty()) {
            remove.setVisibility(View.GONE);
            view.findViewById(R.id.avatar_divider2).setVisibility(View.GONE);
        }
        view.findViewById(R.id.avatar_close).setOnClickListener(v -> dialog.dismiss());
        view.findViewById(R.id.avatar_gallery).setOnClickListener(v -> { dialog.dismiss(); pickAvatar(); });
        view.findViewById(R.id.avatar_camera).setOnClickListener(v -> { dialog.dismiss(); takePhoto(); });
        remove.setOnClickListener(v -> { dialog.dismiss(); clearAvatar(); });
        dialog.show();
    }
    public void clearAvatar() {
        String path = s(user, "avatar");
        if (!path.isEmpty()) new java.io.File(path).delete();
        put(user, "avatar", "");
        store.save();
        toast("Фото удалено");
        render();
    }
    public void takePhoto() {
        try {
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "avatar_" + System.currentTimeMillis() + ".jpg");
            values.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_PICTURES + "/Студия Черненко");
            }
            cameraUri = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (cameraUri == null) { toast("Не удалось создать файл"); return; }
            Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                    .putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraUri)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, 103);
        } catch (Exception error) {
            toast("Камера недоступна");
        }
    }
    public void pickAvatar() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(pick, 102); } catch (android.content.ActivityNotFoundException e) { toast("Галерея недоступна"); }
    }
    private void copyAvatar(android.net.Uri uri) {
        try {
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (java.io.InputStream stream = getContentResolver().openInputStream(uri)) {
                android.graphics.BitmapFactory.decodeStream(stream, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= 512) sample *= 2;
            android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
            options.inSampleSize = sample;
            android.graphics.Bitmap bitmap;
            try (java.io.InputStream stream = getContentResolver().openInputStream(uri)) {
                bitmap = android.graphics.BitmapFactory.decodeStream(stream, null, options);
            }
            if (bitmap == null) { toast("Не удалось загрузить фото"); return; }
            java.io.File directory = new java.io.File(getFilesDir(), "avatars");
            if (!directory.exists()) directory.mkdirs();
            java.io.File target = new java.io.File(directory, Math.abs(email().hashCode()) + ".jpg");
            try (java.io.FileOutputStream stream = new java.io.FileOutputStream(target)) {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, stream);
            }
            bitmap.recycle();
            String previous = s(user, "avatar");
            put(user, "avatar", target.getAbsolutePath());
            store.save();
            if (!previous.isEmpty() && !previous.equals(target.getAbsolutePath())) new java.io.File(previous).delete();
            toast("Фото обновлено");
            render();
        } catch (Exception error) {
            toast("Не удалось загрузить фото");
        }
    }
    public void pickFile(JSONObject order) {
        attachmentOrder = s(order, "id");
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(pick, 101); } catch (android.content.ActivityNotFoundException e) { toast("Файловый менеджер недоступен"); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 102) {
            if (result == RESULT_OK && data != null && data.getData() != null && user != null) copyAvatar(data.getData());
            return;
        }
        if (request == 103) {
            if (result == RESULT_OK && cameraUri != null) copyAvatar(cameraUri);
            android.net.Uri taken = cameraUri;
            cameraUri = null;
            if (taken != null) try { getContentResolver().delete(taken, null, null); } catch (Exception ignored) {}
            return;
        }
        if (request != 101 || result != RESULT_OK || data == null || data.getData() == null || user == null) return;
        JSONObject order = find(store.orders, "id", attachmentOrder == null ? "" : attachmentOrder);
        if (!current(order) || terminal(order) || !(admin() || assigned(order) || owner(order))) return;
        android.net.Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            String name = "Вложение";
            try (android.database.Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) name = cursor.getString(0);
            }
            array(order, "files").put(item("name", name, "uri", uri.toString(), "actor", email()));
            store.record(order, email(), "Добавлен файл: " + name);
            store.save();
            task(order);
        } catch (SecurityException e) { toast("Нет доступа к выбранному файлу"); }
    }
    public void viewFile(JSONObject file) {
        Intent view = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(s(file, "uri")))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(view); } catch (android.content.ActivityNotFoundException | SecurityException e) {
            toast("Не удалось открыть файл");
        }
    }
    private void team() {
        new TeamScreen(this).show(content);
    }
    public void createDesigner() {
        LinearLayout body = dialogBody();
        EditText names = field(body, "Имя и фамилия", "");
        EditText email = field(body, "Email", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = field(body, "Временный пароль", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        kit.passwordToggle(pass, true);
        EditText specialty = field(body, "Специализация", "");
        AlertDialog dialog = new AlertDialog.Builder(this, R.style.StudioDialog).setTitle("Новый дизайнер").setView(body)
                .setNegativeButton("Отмена", null).setPositiveButton("Добавить", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (!validAccount(names, email, pass)) return;
            JSONObject person = store.addUser(value(names), value(email).toLowerCase(Locale.ROOT), value(pass), DESIGNER);
            put(person, "specialty", value(specialty));
            store.save();
            dialog.dismiss();
            render();
        }));
        dialog.show();
    }
    public void editDesigner(JSONObject person) {
        LinearLayout body = dialogBody();
        EditText names = field(body, "Имя и фамилия", s(person, "name"));
        EditText specialty = field(body, "Специализация", s(person, "specialty"));
        CheckBox enabled = inflate(R.layout.item_checkbox);
        enabled.setText("Активный аккаунт");
        enabled.setChecked(person.optBoolean("enabled"));
        add(body, enabled, 8);
        AlertDialog dialog = new AlertDialog.Builder(this, R.style.StudioDialog).setTitle("Профиль дизайнера").setView(body)
                .setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (value(names).isEmpty()) { names.setError("Введите имя"); return; }
            if (!enabled.isChecked() && workload(s(person, "email")) > 0) {
                toast("Сначала переназначьте активные задачи дизайнера"); return;
            }
            put(person, "name", value(names));
            put(person, "specialty", value(specialty));
            put(person, "enabled", enabled.isChecked());
            if (!enabled.isChecked()) {
                for (JSONObject order : entries(store.orders)) {
                    if (OFFER.equals(s(order, "status")) && s(person, "email").equals(s(order, "assignee"))) {
                        store.change(order, QUEUE, "", email(), "Предложение возвращено в очередь");
                    }
                }
            }
            store.save();
            dialog.dismiss();
            render();
        }));
        dialog.show();
    }
    private void notifications() {
        new NotificationsScreen(this).show(content);
    }
    private void analytics() {
        new AnalyticsScreen(this).show(content);
    }
    private void profile() {
        new ProfileScreen(this).show(content);
    }
    @Override public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        if (user != null && !page.equals("Главная")) {
            open(page.equals("Карточка") || page.equals("Форма") ? "Задачи" : "Главная");
        } else if (user == null && showAuth) {
            showAuth = false;
            registering = false;
            render();
        } else {
            finish();
        }
    }
}
