package ru.kubsu.gametheory;

import java.util.Random;

/**
 * Классические эвристические стратегии для Итерационной дилеммы заключенного.
 */
public class ClassicalStrategies {

    /**
     * Стратегия постоянного сотрудничества (Always Cooperate).
     */
    public static class AlwaysCooperate implements Agent {
        @Override
        public String getName() {
            return "Always Cooperate";
        }

        @Override
        public Action act(State state) {
            return Action.COOPERATE;
        }
    }

    /**
     * Стратегия постоянного предательства (Always Defect).
     */
    public static class AlwaysDefect implements Agent {
        @Override
        public String getName() {
            return "Always Defect";
        }

        @Override
        public Action act(State state) {
            return Action.DEFECT;
        }
    }

    /**
     * Стратегия «Око за око» (Tit-for-Tat): начинает с сотрудничества, далее повторяет последний ход оппонента.
     */
    public static class TitForTat implements Agent {
        private boolean isFirstMove = true;
        private Action lastOpponentAction = Action.COOPERATE;

        @Override
        public String getName() {
            return "Tit-for-Tat";
        }

        @Override
        public Action act(State state) {
            if (isFirstMove) {
                return Action.COOPERATE;
            }
            return lastOpponentAction;
        }

        @Override
        public void update(State state, Action action, double reward, State nextState) {
            isFirstMove = false;
            // В векторе состояния nextState признак с индексом 1 — последний ход оппонента
            double oppActionId = nextState.getFeatures()[1];
            lastOpponentAction = Action.fromId((int) Math.round(oppActionId));
        }

        @Override
        public void reset() {
            isFirstMove = true;
            lastOpponentAction = Action.COOPERATE;
        }
    }

    /**
     * Случайная стратегия (Random Agent).
     */
    public static class RandomAgent implements Agent {
        private final Random random;

        public RandomAgent(long seed) {
            this.random = new Random(seed);
        }

        @Override
        public String getName() {
            return "Random";
        }

        @Override
        public Action act(State state) {
            return random.nextBoolean() ? Action.COOPERATE : Action.DEFECT;
        }
    }
}
