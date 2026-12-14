package ru.kubsu.gametheory;

/**
 * Класс состояния среды для агента, включающий историю ходов заданной глубины.
 */
public class State {
    private final double[] features;

    public State(double[] features) {
        this.features = features.clone();
    }

    public double[] getFeatures() {
        return features.clone();
    }

    public int getDimension() {
        return features.length;
    }

    /**
     * Создает начальное состояние (пустая предыстория, заполненная нулями).
     */
    public static State initial(int memoryLength) {
        // Каждый раунд кодируется двумя числами: собственный ход и ход оппонента
        return new State(new double[memoryLength * 2]);
    }

    /**
     * Формирует следующее состояние со сдвигом истории.
     */
    public static State nextState(State current, Action myAction, Action opponentAction) {
        double[] old = current.getFeatures();
        double[] updated = new double[old.length];
        
        // Свежий раунд помещается в начало вектора признаков
        updated[0] = myAction.getId();
        updated[1] = opponentAction.getId();
        
        // Остальные раунды сдвигаются
        System.arraycopy(old, 0, updated, 2, old.length - 2);
        return new State(updated);
    }
}
