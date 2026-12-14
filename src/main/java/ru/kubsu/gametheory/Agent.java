package ru.kubsu.gametheory;

/**
 * Базовый интерфейс участника игры (стратегии/агента).
 */
public interface Agent {
    String getName();

    /**
     * Выбор действия на основе текущего состояния.
     */
    Action act(State state);

    /**
     * Обновление внутренних параметров агента (обучение).
     */
    default void update(State state, Action action, double reward, State nextState) {
        // По умолчанию для статических стратегий ничего не требуется
    }

    /**
     * Сброс внутреннего состояния перед новым поединком.
     */
    default void reset() {
    }
}
