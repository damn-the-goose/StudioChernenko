package com.studiospace.app.domain;

/** Справочник категорий, диапазоны и базовая стоимость. */
public final class Catalog {
    public static final String[] CATEGORIES = {
            "Баннер", "Логотип", "Презентация", "Картинка для поста",
            "Сторис", "Оформление соцсетей", "Сайт", "Другое"
    };
    public static final String[] PRIORITIES = {"Низкий", "Средний", "Высокий"};
    public static final String OTHER = "Другое";

    private Catalog() {}

    public static int minPrice(String category) {
        switch (category) {
            case "Баннер": return 400;
            case "Логотип": return 1500;
            case "Презентация": return 100;
            case "Картинка для поста": return 300;
            case "Сторис": return 200;
            case "Оформление соцсетей": return 1000;
            case "Сайт": return 500;
            default: return 0;
        }
    }

    public static int maxPrice(String category) {
        switch (category) {
            case "Баннер": return 700;
            case "Логотип": return 3000;
            case "Презентация": return 200;
            case "Картинка для поста": return 500;
            case "Сторис": return 350;
            case "Оформление соцсетей": return 2500;
            case "Сайт": return 1000;
            default: return 0;
        }
    }

    /** Базовая ставка для новых заказов. Для «Другое» цену назначает руководитель. */
    public static int defaultPrice(String category) {
        int min = minPrice(category);
        int max = maxPrice(category);
        return min == 0 || max == 0 ? 0 : (min + max) / 2;
    }

    public static String priceRange(String category) {
        int min = minPrice(category);
        int max = maxPrice(category);
        if (min == 0 && max == 0) return "назначает руководитель";
        return min + "–" + max + " ₽";
    }
}
