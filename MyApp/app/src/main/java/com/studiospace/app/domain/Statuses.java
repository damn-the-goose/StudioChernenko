package com.studiospace.app.domain;

/** Статусы заказа и их порядок. */
public final class Statuses {
    public static final String NEW = "Новый";
    public static final String QUEUE = "Ожидает назначения";
    public static final String OFFER = "Ожидает ответа дизайнера";
    public static final String WORK = "В работе";
    public static final String REVIEW = "На проверке";
    public static final String REVISIONS = "На правках";
    public static final String DONE = "Завершён";
    public static final String CANCELLED = "Отменён";
    public static final String[] ALL = {NEW, QUEUE, OFFER, WORK, REVIEW, REVISIONS, DONE, CANCELLED};

    private Statuses() {}
}
