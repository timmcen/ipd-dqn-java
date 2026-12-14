package ru.kubsu.gametheory;

/**
 * Перечисление возможных действий агента в игре «Дилемма заключенного».
 */
public enum Action {
    COOPERATE(0, "Сотрудничать"),
    DEFECT(1, "Предать");

    private final int id;
    private final String description;

    Action(int id, String description) {
        this.id = id;
        this.description = description;
    }

    public int getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public static Action fromId(int id) {
        return id == 0 ? COOPERATE : DEFECT;
    }
}
