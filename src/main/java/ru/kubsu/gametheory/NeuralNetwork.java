package ru.kubsu.gametheory;

import java.util.Random;

/**
 * Полносвязная двухслойная нейронная сеть для аппроксимации Q-функции.
 * Реализована на чистой Java без внешних библиотек.
 */
public class NeuralNetwork {
    private final int inputDim;
    private final int hiddenDim;
    private final int outputDim;
    private final double learningRate;

    // Весовые матрицы и смещения
    private final double[][] weights1; // [inputDim][hiddenDim]
    private final double[] biases1;    // [hiddenDim]
    private final double[][] weights2; // [hiddenDim][outputDim]
    private final double[] biases2;    // [outputDim]

    // Промежуточные значения для обратного распространения (Backpropagation)
    private double[] lastInput;
    private double[] hiddenZ;
    private double[] hiddenA;
    private double[] lastOutput;

    public NeuralNetwork(int inputDim, int hiddenDim, int outputDim, double learningRate, long seed) {
        this.inputDim = inputDim;
        this.hiddenDim = hiddenDim;
        this.outputDim = outputDim;
        this.learningRate = learningRate;

        this.weights1 = new double[inputDim][hiddenDim];
        this.biases1 = new double[hiddenDim];
        this.weights2 = new double[hiddenDim][outputDim];
        this.biases2 = new double[outputDim];

        initWeights(new Random(seed));
    }

    /**
     * Инициализация весов методом Ксавье (Xavier / Glorot Uniform).
     */
    private void initWeights(Random rnd) {
        double limit1 = Math.sqrt(6.0 / (inputDim + hiddenDim));
        for (int i = 0; i < inputDim; i++) {
            for (int j = 0; j < hiddenDim; j++) {
                weights1[i][j] = (rnd.nextDouble() * 2.0 - 1.0) * limit1;
            }
        }
        for (int j = 0; j < hiddenDim; j++) {
            biases1[j] = 0.0;
        }

        double limit2 = Math.sqrt(6.0 / (hiddenDim + outputDim));
        for (int j = 0; j < hiddenDim; j++) {
            for (int k = 0; k < outputDim; k++) {
                weights2[j][k] = (rnd.nextDouble() * 2.0 - 1.0) * limit2;
            }
        }
        for (int k = 0; k < outputDim; k++) {
            biases2[k] = 0.0;
        }
    }

    private double relu(double x) {
        return Math.max(0.0, x);
    }

    private double reluDerivative(double x) {
        return x > 0.0 ? 1.0 : 0.0;
    }

    /**
     * Прямой проход (Forward pass) вычисления вектора Q(s, *).
     */
    public double[] forward(double[] x) {
        this.lastInput = x.clone();
        this.hiddenZ = new double[hiddenDim];
        this.hiddenA = new double[hiddenDim];

        for (int j = 0; j < hiddenDim; j++) {
            double sum = biases1[j];
            for (int i = 0; i < inputDim; i++) {
                sum += x[i] * weights1[i][j];
            }
            hiddenZ[j] = sum;
            hiddenA[j] = relu(sum);
        }

        this.lastOutput = new double[outputDim];
        for (int k = 0; k < outputDim; k++) {
            double sum = biases2[k];
            for (int j = 0; j < hiddenDim; j++) {
                sum += hiddenA[j] * weights2[j][k];
            }
            lastOutput[k] = sum;
        }
        return lastOutput.clone();
    }

    /**
     * Шаг обратного распространения ошибки (Backpropagation) по методу стохастического градиентного спуска (SGD).
     */
    public double trainStep(double[] x, int action, double target) {
        double[] qValues = forward(x);
        double error = qValues[action] - target;

        // Градиент выходного слоя (MSE)
        double[] deltaOut = new double[outputDim];
        deltaOut[action] = error;

        // Градиент скрытого слоя
        double[] deltaHidden = new double[hiddenDim];
        for (int j = 0; j < hiddenDim; j++) {
            double sum = 0.0;
            for (int k = 0; k < outputDim; k++) {
                sum += deltaOut[k] * weights2[j][k];
            }
            deltaHidden[j] = sum * reluDerivative(hiddenZ[j]);
        }

        // Обновление весов второго слоя
        for (int j = 0; j < hiddenDim; j++) {
            for (int k = 0; k < outputDim; k++) {
                weights2[j][k] -= learningRate * deltaOut[k] * hiddenA[j];
            }
        }
        for (int k = 0; k < outputDim; k++) {
            biases2[k] -= learningRate * deltaOut[k];
        }

        // Обновление весов первого слоя
        for (int i = 0; i < inputDim; i++) {
            for (int j = 0; j < hiddenDim; j++) {
                weights1[i][j] -= learningRate * deltaHidden[j] * lastInput[i];
            }
        }
        for (int j = 0; j < hiddenDim; j++) {
            biases1[j] -= learningRate * deltaHidden[j];
        }

        return error * error;
    }
}
