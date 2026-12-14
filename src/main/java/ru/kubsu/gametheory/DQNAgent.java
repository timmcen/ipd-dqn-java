package ru.kubsu.gametheory;

import java.util.Random;

/**
 * Нейросетевой агент Q-обучения (Deep Q-Learning Agent).
 */
public class DQNAgent implements Agent {
    private final String name;
    private final NeuralNetwork network;
    private final double gamma;
    private double epsilon;
    private final double epsilonMin;
    private final double epsilonDecay;
    private final Random random;
    private boolean training = true;

    public DQNAgent(String name, int stateDim, int hiddenDim, double lr, double gamma,
                    double epsilonStart, double epsilonMin, double epsilonDecay, long seed) {
        this.name = name;
        this.network = new NeuralNetwork(stateDim, hiddenDim, 2, lr, seed);
        this.gamma = gamma;
        this.epsilon = epsilonStart;
        this.epsilonMin = epsilonMin;
        this.epsilonDecay = epsilonDecay;
        this.random = new Random(seed);
    }

    @Override
    public String getName() {
        return name;
    }

    public void setTraining(boolean training) {
        this.training = training;
    }

    public double getEpsilon() {
        return epsilon;
    }

    public NeuralNetwork getNetwork() {
        return network;
    }

    @Override
    public Action act(State state) {
        if (training && random.nextDouble() < epsilon) {
            return random.nextBoolean() ? Action.COOPERATE : Action.DEFECT;
        }
        double[] qValues = network.forward(state.getFeatures());
        // Выбираем действие с максимальной ожидаемой полезностью
        if (qValues[Action.COOPERATE.getId()] > qValues[Action.DEFECT.getId()]) {
            return Action.COOPERATE;
        } else if (qValues[Action.COOPERATE.getId()] < qValues[Action.DEFECT.getId()]) {
            return Action.DEFECT;
        } else {
            return random.nextBoolean() ? Action.COOPERATE : Action.DEFECT;
        }
    }

    @Override
    public void update(State state, Action action, double reward, State nextState) {
        if (!training) {
            return;
        }
        double[] nextQ = network.forward(nextState.getFeatures());
        double maxNextQ = Math.max(nextQ[0], nextQ[1]);
        double target = reward + gamma * maxNextQ;

        network.trainStep(state.getFeatures(), action.getId(), target);

        // Постепенное снижение коэффициента исследования (Exploration Decay)
        if (epsilon > epsilonMin) {
            epsilon = Math.max(epsilonMin, epsilon * epsilonDecay);
        }
    }

    @Override
    public void reset() {
        // При необходимости можно сбрасывать локальную память раунда
    }
}
