package com.studiospace.app.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.studiospace.app.domain.OrderRules;
import com.studiospace.app.domain.Catalog;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.domain.Statuses;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.security.SecureRandom;
import java.time.LocalDate;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class StudioStore extends SQLiteOpenHelper {
    public static final String ADMIN = Roles.ADMIN, DESIGNER = Roles.DESIGNER, CLIENT = Roles.CLIENT;
    public static final String NEW = Statuses.NEW, QUEUE = Statuses.QUEUE, OFFER = Statuses.OFFER,
            WORK = Statuses.WORK, REVIEW = Statuses.REVIEW, REVISIONS = Statuses.REVISIONS,
            DONE = Statuses.DONE, CANCELLED = Statuses.CANCELLED;
    public static final String[] STATUSES = Statuses.ALL;
    public final JSONArray users, orders, events;
    private final JSONObject state;

    public StudioStore(Context context) {
        super(context, "studio.db", null, 1);
        JSONObject loaded = new JSONObject();
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT payload FROM studio WHERE id=1", null)) {
            if (cursor.moveToFirst()) loaded = new JSONObject(cursor.getString(0));
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        state = loaded;
        users = array(state, "users");
        orders = array(state, "orders");
        events = array(state, "events");
        if (users.length() == 0) {
            addUser("Мария Петрова", "admin@studio.demo", "Studio123", ADMIN);
            addUser("Анна Петрова", "design@studio.demo", "Studio123", DESIGNER);
            addUser("Иван Смирнов", "ivan@studio.demo", "Studio123", DESIGNER);
            addUser("Алексей Орлов", "client@studio.demo", "Studio123", CLIENT);
            JSONObject banner = newOrder("Баннер для акции", "Баннер", "Подготовить баннер для весенней акции. Использовать фирменные цвета.",
                    LocalDate.now().plusDays(1).toString(), "Высокий", "client@studio.demo");
            change(banner, WORK, "design@studio.demo", "admin@studio.demo", "Назначен дизайнер");
            JSONObject logo = newOrder("Логотип для бренда", "Логотип", "Разработать логотип и предложить два цветовых решения.",
                    LocalDate.now().plusDays(4).toString(), "Средний", "client@studio.demo");
            change(logo, QUEUE, "", "admin@studio.demo", "Открыт для команды");
            newOrder("Презентация продукта", "Презентация", "Оформить презентацию новой коллекции.",
                    LocalDate.now().plusDays(2).toString(), "Средний", "client@studio.demo");
            save();
        }
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE studio (id INTEGER PRIMARY KEY, payload TEXT NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Unsupported database version");
    }
    public void save() {
        getWritableDatabase().execSQL("INSERT OR REPLACE INTO studio VALUES (1, ?)", new Object[]{state.toString()});
    }
    public static JSONObject item(Object... fields) {
        JSONObject result = new JSONObject();
        for (int index = 0; index < fields.length; index += 2) put(result, (String) fields[index], fields[index + 1]);
        return result;
    }
    public static void put(JSONObject object, String key, Object value) {
        try { object.put(key, value); } catch (JSONException error) { throw new IllegalArgumentException(error); }
    }
    public static JSONArray array(JSONObject object, String key) {
        JSONArray value = object.optJSONArray(key);
        if (value == null) { value = new JSONArray(); put(object, key, value); }
        return value;
    }
    public static JSONObject find(JSONArray data, String key, String value) {
        for (int i = 0; i < data.length(); i++) {
            JSONObject entry = data.optJSONObject(i);
            if (entry.optString(key).equals(value)) return entry;
        }
        return null;
    }
    public JSONObject addUser(String name, String email, String password, String role) {
        JSONObject user = item("name", name, "email", email, "role", role, "enabled", true, "notifications", true);
        setPassword(user, password);
        users.put(user);
        return user;
    }

    /** Устанавливает новый пароль и соль для аккаунта. */
    public void setPassword(JSONObject user, String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        put(user, "salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP));
        put(user, "password", passwordHash(password, salt));
    }
    public JSONObject signIn(String email, String password) {
        JSONObject user = find(users, "email", email);
        if (user == null || !user.optBoolean("enabled")) return null;
        byte[] salt = android.util.Base64.decode(user.optString("salt"), android.util.Base64.NO_WRAP);
        byte[] stored = android.util.Base64.decode(user.optString("password"), android.util.Base64.NO_WRAP);
        byte[] actual = android.util.Base64.decode(passwordHash(password, salt), android.util.Base64.NO_WRAP);
        return java.security.MessageDigest.isEqual(stored, actual) ? user : null;
    }
    private static String passwordHash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return android.util.Base64.encodeToString(hash, android.util.Base64.NO_WRAP);
        } catch (java.security.GeneralSecurityException error) {
            throw new IllegalStateException(error);
        } finally { spec.clearPassword(); }
    }
    public JSONObject newOrder(String title, String category, String description, String due, String priority, String client) {
        JSONObject order = item("id", java.util.UUID.randomUUID().toString(), "title", title, "category", category,
                "description", description, "due", due, "priority", priority, "client", client,
                "price", Catalog.defaultPrice(category), "complex", false, "paid", false,
                "status", NEW, "assignee", "", "created", System.currentTimeMillis());
        orders.put(order);
        record(order, client, "Заказ создан");
        return order;
    }
    public void record(JSONObject order, String actor, String message) {
        JSONObject event = item("order", order.optString("id"), "actor", actor,
                "label", message, "time", System.currentTimeMillis());
        array(order, "history").put(event);
        events.put(event);
    }
    public void change(JSONObject order, String status, String assignee, String actor, String label) {
        put(order, "status", status);
        put(order, "assignee", assignee);
        record(order, actor, label);
    }
    public static boolean visible(JSONObject order, JSONObject viewer) {
        return OrderRules.visible(viewer.optString("role"), viewer.optString("email"),
                order.optString("client"), order.optString("assignee"), order.optString("status"));
    }
}
