package ru.kubsu.gametheory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;

/**
 * Главный класс приложения: запускает интерактивный графический интерфейс (по умолчанию)
 * или пакетный консольный режим при передаче флага --cli.
 */
public class Main {
    public static void main(String[] args) {
        boolean cliMode = GraphicsEnvironment.isHeadless();
        for (String arg : args) {
            if ("--cli".equalsIgnoreCase(arg)) {
                cliMode = true;
                break;
            }
        }

        if (cliMode) {
            runCli();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new SimulatorUI().setVisible(true);
        });
    }

    /**
     * Пакетный консольный режим для воспроизведения экспериментов и генерации CSV-отчетов.
     */
    public static void runCli() {
        System.out.println("==========================================================================");
        System.out.println("  МОДЕЛИРОВАНИЕ МНОГОАГЕНТНОЙ СИСТЕМЫ Q-ОБУЧЕНИЯ (КубГУ ФКТИПМ)");
        System.out.println("==========================================================================");

        int memoryLength = 2; // глубина памяти (2 последних раунда = 4 признака)
        int stateDim = memoryLength * 2;
        int hiddenDim = 16;
        double lr = 0.02;
        double gamma = 0.90;
        double epsStart = 1.0;
        double epsMin = 0.02;
        double epsDecay = 0.998;

        System.out.println("1. Инициализация агентов...");
        DQNAgent neuralAgent1 = new DQNAgent("Neural-Agent-1", stateDim, hiddenDim, lr, gamma, epsStart, epsMin, epsDecay, 42L);
        DQNAgent neuralAgent2 = new DQNAgent("Neural-Agent-2", stateDim, hiddenDim, lr, gamma, epsStart, epsMin, epsDecay, 123L);

        int trainingEpisodes = 1500;
        int roundsPerEpisode = 100;

        String trainingCsv = "data/training_convergence.csv";
        String matchesCsv = "data/tournament_matches.csv";
        String standingsCsv = "data/tournament_standings.csv";

        System.out.println("2. Запуск процесса обучения по схеме Self-Play (" + trainingEpisodes + " эпох)...");
        System.out.printf("%-8s | %-10s | %-12s | %-12s | %-10s | %-10s%n",
                "Эпоха", "Epsilon", "Награда А1", "Награда А2", "Кооп А1", "Кооп А2");
        System.out.println("--------------------------------------------------------------------------");

        Tournament.trainSelfPlay(neuralAgent1, neuralAgent2, trainingEpisodes, roundsPerEpisode, memoryLength, trainingCsv,
                (epoch, eps, r1, r2, c1, c2) -> {
                    System.out.printf("%-8d | %-10.4f | %-12.2f | %-12.2f | %-9.1f%% | %-9.1f%%%n",
                            epoch, eps, r1, r2, c1 * 100, c2 * 100);
                });

        System.out.println("\n3. Обучение завершено. Проведение турнира против классических стратегий...");
        List<Agent> tournamentAgents = new ArrayList<>();
        tournamentAgents.add(neuralAgent1);
        tournamentAgents.add(new ClassicalStrategies.TitForTat());
        tournamentAgents.add(new ClassicalStrategies.AlwaysDefect());
        tournamentAgents.add(new ClassicalStrategies.AlwaysCooperate());
        tournamentAgents.add(new ClassicalStrategies.RandomAgent(999L));

        Tournament.runRoundRobin(tournamentAgents, 200, memoryLength, matchesCsv, standingsCsv);
        System.out.println("Экспериментальные данные успешно сохранены в папку 'data/'!");
    }
}
