package com.studiospace.app.ui;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.studiospace.app.data.StudioStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/** То, что экрану нужно от Activity: данные, навигация и общие действия. */
public interface ScreenHost {
    StudioStore store();
    JSONObject user();
    UiKit ui();

    String role();
    String email();
    boolean admin();
    boolean client();

    List<JSONObject> orders();
    List<JSONObject> entries(JSONArray array);

    boolean assigned(JSONObject order);
    boolean owner(JSONObject order);
    boolean current(JSONObject order);
    boolean terminal(JSONObject order);
    boolean overdue(JSONObject order);

    String name(String address);
    long workload(String address);
    int complexCount(String address);
    String nearestDeadline(String address);
    String timestamp(JSONObject event);

    String query();
    void query(String value);
    String filter();
    void filter(String value);
    String categoryFilter();
    void categoryFilter(String value);
    boolean deadlineSort();
    void deadlineSort(boolean value);
    java.time.LocalDate day();
    void day(java.time.LocalDate value);
    int calendarMode();
    void calendarMode(int value);
    boolean calendarMine();
    void calendarMine(boolean value);
    boolean overdueOnly();
    void overdueOnly(boolean value);
    boolean showClients();
    void showClients(boolean value);

    String selectedOrder();
    void selectedOrder(String value);
    boolean showAuth();
    void showAuth(boolean value);
    boolean registering();
    void registering(boolean value);
    void logout();

    void demo();
    void loginComplete();
    void completeLogin(JSONObject account);
    void ensureNotificationPermission();
    void configureSpinner(Spinner spinner, String[] choices, String selected);
    void chooseDate(LocalDate initial, Consumer<LocalDate> selected);
    void transition(JSONObject order, String status, String assignee, String message);
    void comment(JSONObject order, String purpose);
    void selectDesigner(JSONObject order, boolean offer);
    void pickFile(JSONObject order);
    void viewFile(JSONObject file);
    void avatarViewer();
    void pickAvatar();
    void takePhoto();
    void clearAvatar();
    String themeName();
    void themeMenu(View anchor);

    void open(String page);
    void render();
    void toast(String message);
    void task(JSONObject order);
    void taskCard(LinearLayout parent, JSONObject order);
    void metricRow(String first, long one, String second, long two);
    void fillAvatar(JSONObject person, android.widget.ImageView photo, android.widget.TextView letter);

    void filters();
    void createDesigner();
    void editDesigner(JSONObject person);
    void createClient();
    void changePassword();
}
