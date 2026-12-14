package ru.kubsu.gametheory;

/**
 * Среда моделирования «Дилеммы заключенного» (Prisoner's Dilemma).
 * Задает матрицу выплат и осуществляет смену состояний.
 */
public class GameEnvironment {
    // Классические выплаты: T > R > P > S, 2R > T + S
    public static final double R = 3.0; // Reward за взаимное сотрудничество (C, C)
    public static final double T = 5.0; // Temptation за одностороннее предательство (D, C)
    public static final double S = 0.0; // Sucker's payoff жертве предательства (C, D)
    public static final double P = 1.0; // Punishment за взаимное предательство (D, D)

    private final int memoryLength;
    private State stateAgent1;
    private State stateAgent2;

    public GameEnvironment(int memoryLength) {
        this.memoryLength = memoryLength;
        reset();
    }

    public void reset() {
        this.stateAgent1 = State.initial(memoryLength);
        this.stateAgent2 = State.initial(memoryLength);
    }

    public State getStateAgent1() {
        return stateAgent1;
    }

    public State getStateAgent2() {
        return stateAgent2;
    }

    /**
     * Результат одного раунда игры.
     */
    public record StepResult(double reward1, double reward2, State nextState1, State nextState2) {}

    /**
     * Выполнение одного раунда взаимодействия двух агентов.
     */
    public StepResult step(Action action1, Action action2) {
        double r1;
        double r2;

        if (action1 == Action.COOPERATE && action2 == Action.COOPERATE) {
            r1 = R;
            r2 = R;
        } else if (action1 == Action.COOPERATE && action2 == Action.DEFECT) {
            r1 = S;
            r2 = T;
        } else if (action1 == Action.DEFECT && action2 == Action.COOPERATE) {
            r1 = T;
            r2 = S;
        } else {
            r1 = P;
            r2 = P;
        }

        State next1 = State.nextState(stateAgent1, action1, action2);
        State next2 = State.nextState(stateAgent2, action2, action1);

        this.stateAgent1 = next1;
        this.stateAgent2 = next2;

        return new StepResult(r1, r2, next1, next2);
    }
}
