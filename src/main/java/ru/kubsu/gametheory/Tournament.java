package ru.kubsu.gametheory;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Класс проведения симуляций, обучения и турниров между агентами.
 */
public class Tournament {

    /**
     * Результат серии раундов между двумя агентами.
     */
    public record MatchResult(Agent agent1, Agent agent2, double score1, double score2,
                              int rounds, int coopCount1, int coopCount2) {
        public double avgReward1() {
            return score1 / rounds;
        }

        public double avgReward2() {
            return score2 / rounds;
        }

        public double coopRate1() {
            return (double) coopCount1 / rounds;
        }

        public double coopRate2() {
            return (double) coopCount2 / rounds;
        }
    }

    /**
     * Симуляция поединка из rounds раундов.
     */
    public static MatchResult playMatch(Agent a1, Agent a2, int rounds, int memoryLength, boolean train) {
        GameEnvironment env = new GameEnvironment(memoryLength);
        a1.reset();
        a2.reset();

        double totalScore1 = 0;
        double totalScore2 = 0;
        int coop1 = 0;
        int coop2 = 0;

        for (int r = 0; r < rounds; r++) {
            State s1 = env.getStateAgent1();
            State s2 = env.getStateAgent2();

            Action act1 = a1.act(s1);
            Action act2 = a2.act(s2);

            if (act1 == Action.COOPERATE) coop1++;
            if (act2 == Action.COOPERATE) coop2++;

            GameEnvironment.StepResult res = env.step(act1, act2);
            totalScore1 += res.reward1();
            totalScore2 += res.reward2();

            a1.update(s1, act1, res.reward1(), res.nextState1());
            a2.update(s2, act2, res.reward2(), res.nextState2());
        }

        return new MatchResult(a1, a2, totalScore1, totalScore2, rounds, coop1, coop2);
    }

    /**
     * Обучение двух нейросетевых агентов по схеме Self-Play с экспортом данных в CSV.
     */
    public static void trainSelfPlay(DQNAgent a1, DQNAgent a2, int episodes, int roundsPerEpisode,
                                     int memoryLength, String csvPath, ConvergenceCallback callback) {
        trainSelfPlay(a1, a2, episodes, roundsPerEpisode, memoryLength, csvPath, 100, callback);
    }

    /**
     * Обучение двух нейросетевых агентов по схеме Self-Play с настраиваемым шагом уведомления.
     */
    public static void trainSelfPlay(DQNAgent a1, DQNAgent a2, int episodes, int roundsPerEpisode,
                                     int memoryLength, String csvPath, int callbackStep, ConvergenceCallback callback) {
        a1.setTraining(true);
        a2.setTraining(true);

        try {
            if (csvPath != null) {
                Files.createDirectories(Paths.get(csvPath).getParent());
            }
        } catch (IOException ignored) {}

        try (PrintWriter writer = csvPath != null ? new PrintWriter(new FileWriter(csvPath)) : null) {
            if (writer != null) {
                writer.println("epoch,epsilon,reward1,reward2,coop1,coop2");
            }

            for (int ep = 1; ep <= episodes; ep++) {
                MatchResult res = playMatch(a1, a2, roundsPerEpisode, memoryLength, true);

                if (writer != null) {
                    writer.printf(Locale.US, "%d,%.5f,%.4f,%.4f,%.4f,%.4f%n",
                            ep, a1.getEpsilon(), res.avgReward1(), res.avgReward2(),
                            res.coopRate1(), res.coopRate2());
                }

                if (callback != null && (ep % callbackStep == 0 || ep == 1 || ep == episodes)) {
                    callback.onEpoch(ep, a1.getEpsilon(), res.avgReward1(), res.avgReward2(),
                            res.coopRate1(), res.coopRate2());
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при сохранении training_convergence.csv: " + e.getMessage());
        }
    }

    @FunctionalInterface
    public interface ConvergenceCallback {
        void onEpoch(int epoch, double epsilon, double r1, double r2, double coop1, double coop2);
    }

    /**
     * Проведение турнира по круговой системе между всеми представленными агентами с экспортом результатов.
     */
    public static List<MatchResult> runRoundRobin(List<Agent> agents, int roundsPerMatch, int memoryLength,
                                                  String matchCsvPath, String standingsCsvPath) {
        System.out.println("==========================================================================");
        System.out.println("  РЕЗУЛЬТАТЫ КРУГОВОГО ТУРНИРА (Итерационная дилемма заключенного)");
        System.out.println("==========================================================================");
        System.out.printf("%-18s | %-18s | %-10s | %-10s | %-8s | %-8s%n",
                "Игрок 1", "Игрок 2", "Счет И1", "Счет И2", "Кооп 1", "Кооп 2");
        System.out.println("--------------------------------------------------------------------------");

        List<MatchResult> results = new ArrayList<>();
        Map<String, Double> totalScores = new LinkedHashMap<>();
        Map<String, Integer> totalMatches = new LinkedHashMap<>();

        for (Agent a : agents) {
            totalScores.put(a.getName(), 0.0);
            totalMatches.put(a.getName(), 0);
        }

        try {
            Files.createDirectories(Paths.get(matchCsvPath).getParent());
        } catch (IOException ignored) {}

        try (PrintWriter matchWriter = new PrintWriter(new FileWriter(matchCsvPath))) {
            matchWriter.println("agent1,agent2,avg_reward1,avg_reward2,coop1_pct,coop2_pct,rounds");

            for (int i = 0; i < agents.size(); i++) {
                for (int j = i + 1; j < agents.size(); j++) {
                    Agent a1 = agents.get(i);
                    Agent a2 = agents.get(j);

                    if (a1 instanceof DQNAgent dq1) dq1.setTraining(false);
                    if (a2 instanceof DQNAgent dq2) dq2.setTraining(false);

                    MatchResult res = playMatch(a1, a2, roundsPerMatch, memoryLength, false);
                    results.add(res);

                    totalScores.put(a1.getName(), totalScores.get(a1.getName()) + res.avgReward1());
                    totalMatches.put(a1.getName(), totalMatches.get(a1.getName()) + 1);

                    totalScores.put(a2.getName(), totalScores.get(a2.getName()) + res.avgReward2());
                    totalMatches.put(a2.getName(), totalMatches.get(a2.getName()) + 1);

                    System.out.printf("%-18s | %-18s | %-10.2f | %-10.2f | %-7.1f%% | %-7.1f%%%n",
                            a1.getName(), a2.getName(), res.avgReward1(), res.avgReward2(),
                            res.coopRate1() * 100, res.coopRate2() * 100);

                    matchWriter.printf(Locale.US, "%s,%s,%.2f,%.2f,%.1f,%.1f,%d%n",
                            a1.getName(), a2.getName(), res.avgReward1(), res.avgReward2(),
                            res.coopRate1() * 100, res.coopRate2() * 100, roundsPerMatch);
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при сохранении match results: " + e.getMessage());
        }

        System.out.println("==========================================================================");

        // Итоговая таблица лидеров
        record Standing(String agent, double avgScore) {}
        List<Standing> standings = new ArrayList<>();
        for (String name : totalScores.keySet()) {
            double avg = totalScores.get(name) / totalMatches.get(name);
            standings.add(new Standing(name, avg));
        }
        standings.sort((s1, s2) -> Double.compare(s2.avgScore(), s1.avgScore()));

        System.out.println("\n  ИТОГОВЫЙ РЕЙТИНГ ТУРНИРА:");
        System.out.printf("%-6s | %-20s | %-12s%n", "Место", "Стратегия", "Средний балл");
        System.out.println("----------------------------------------------");

        try (PrintWriter stWriter = new PrintWriter(new FileWriter(standingsCsvPath))) {
            stWriter.println("rank,strategy,avg_score");
            for (int idx = 0; idx < standings.size(); idx++) {
                Standing s = standings.get(idx);
                System.out.printf("%-6d | %-20s | %-12.2f%n", idx + 1, s.agent(), s.avgScore());
                stWriter.printf(Locale.US, "%d,%s,%.2f%n", idx + 1, s.agent(), s.avgScore());
            }
        } catch (IOException e) {
            System.err.println("Ошибка при сохранении standings: " + e.getMessage());
        }
        System.out.println("----------------------------------------------\n");

        return results;
    }
}
