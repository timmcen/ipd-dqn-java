package ru.kubsu.gametheory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Графический интерфейс пользователя для многоагентной системы
 * нейросетевого Q-обучения в Итерационной дилемме заключенного.
 */
public class SimulatorUI extends JFrame {
    private static final Color COLOR_BG = new Color(246, 248, 251);
    private static final Color COLOR_AGENT1 = new Color(33, 102, 172);
    private static final Color COLOR_AGENT2 = new Color(214, 96, 77);
    private static final Color COLOR_EPS = new Color(65, 171, 93);
    private static final Color COLOR_ACCENT = new Color(25, 118, 210);

    // Текущее состояние модели
    private int currentMemoryLength = 2;
    private DQNAgent trainedAgent1;
    private DQNAgent trainedAgent2;
    private volatile boolean isTraining = false;

    // Компоненты вкладки "Обучение Self-Play"
    private JSpinner spMemory, spHidden, spEpisodes, spRounds, spSeed1, spSeed2;
    private JTextField tfLr, tfGamma, tfEpsStart, tfEpsMin, tfEpsDecay;
    private JButton btnTrain, btnResetParams;
    private JProgressBar progressBar;
    private JLabel lblStatus;
    private RewardChartPanel rewardChart;
    private CoopChartPanel coopChart;
    private DefaultTableModel convergenceModel;

    // Компоненты вкладки "Турнир"
    private JCheckBox cbAgent1, cbAgent2, cbTft, cbAllD, cbAllC, cbRandom;
    private JSpinner spTourRounds;
    private JButton btnRunTournament;
    private DefaultTableModel matchesModel, standingsModel;
    private StandingsBarPanel standingsBarPanel;

    // Компоненты вкладки "Интерактивный матч"
    private JComboBox<String> cmbOpponent;
    private JButton btnNewMatch, btnCooperate, btnDefect;
    private JLabel lblHumanScore, lblAiScore, lblRoundInfo, lblLastMove, lblQValues;
    private DefaultTableModel playHistoryModel;
    private GameEnvironment playEnv;
    private Agent playOpponent;
    private int playRound = 0;
    private double humanScore = 0;
    private double aiScore = 0;

    // Компоненты вкладки "Инспектор Q-сети"
    private DefaultTableModel qPolicyModel;
    private JLabel lblPolicySummary;

    public SimulatorUI() {
        super("Многоагентная система Q-обучения — Итерационная дилемма заключенного (КубГУ ФКТИПМ)");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1220, 820);
        setMinimumSize(new Dimension(1020, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG);

        initAgentsFromParams(2, 16, 0.02, 0.90, 1.0, 0.02, 0.998, 42L, 123L);
        initLayout();
        resetInteractiveMatch();
        refreshPolicyInspector();
    }

    private void initAgentsFromParams(int memory, int hidden, double lr, double gamma,
                                      double epsStart, double epsMin, double epsDecay, long s1, long s2) {
        this.currentMemoryLength = memory;
        int stateDim = memory * 2;
        this.trainedAgent1 = new DQNAgent("Neural-Agent-1", stateDim, hidden, lr, gamma, epsStart, epsMin, epsDecay, s1);
        this.trainedAgent2 = new DQNAgent("Neural-Agent-2", stateDim, hidden, lr, gamma, epsStart, epsMin, epsDecay, s2);
    }

    private void initLayout() {
        setLayout(new BorderLayout(8, 8));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(27, 54, 93));
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("Многоагентная система нейросетевого Q-обучения (Java SE 21)");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JLabel subtitle = new JLabel("Итерационная дилемма заключенного | Self-Play | Турнир стратегий | Интерактивный режим");
        subtitle.setForeground(new Color(200, 220, 245));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabs.addTab("1. Обучение Self-Play", buildTrainingTab());
        tabs.addTab("2. Круговой турнир", buildTournamentTab());
        tabs.addTab("3. Игра: Игрок vs Агент", buildInteractivePlayTab());
        tabs.addTab("4. Инспектор Q-сети", buildPolicyTab());
        add(tabs, BorderLayout.CENTER);

        JPanel statusPanel = new JPanel(new BorderLayout(10, 0));
        statusPanel.setBorder(new EmptyBorder(4, 12, 6, 12));
        lblStatus = new JLabel("Готово к работе. Нажмите «Запустить обучение Self-Play» или выберите другую вкладку.");
        progressBar = new JProgressBar(0, 100);
        progressBar.setPreferredSize(new Dimension(220, 18));
        progressBar.setStringPainted(true);
        statusPanel.add(lblStatus, BorderLayout.CENTER);
        statusPanel.add(progressBar, BorderLayout.EAST);
        add(statusPanel, BorderLayout.SOUTH);
    }

    // =========================================================================
    // ВКЛАДКА 1: ОБУЧЕНИЕ SELF-PLAY
    // =========================================================================
    private JPanel buildTrainingTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Левая панель настроек
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setPreferredSize(new Dimension(290, 0));

        JPanel form = new JPanel(new GridLayout(11, 2, 6, 6));
        form.setBorder(new TitledBorder("Параметры модели и обучения"));

        spMemory = new JSpinner(new SpinnerNumberModel(2, 1, 5, 1));
        spHidden = new JSpinner(new SpinnerNumberModel(16, 4, 128, 4));
        tfLr = new JTextField("0.02");
        tfGamma = new JTextField("0.90");
        tfEpsStart = new JTextField("1.0");
        tfEpsMin = new JTextField("0.02");
        tfEpsDecay = new JTextField("0.998");
        spEpisodes = new JSpinner(new SpinnerNumberModel(1500, 100, 10000, 100));
        spRounds = new JSpinner(new SpinnerNumberModel(100, 10, 500, 10));
        spSeed1 = new JSpinner(new SpinnerNumberModel(42, 1, 99999, 1));
        spSeed2 = new JSpinner(new SpinnerNumberModel(123, 1, 99999, 1));

        addRow(form, "Глубина памяти (M):", spMemory);
        addRow(form, "Скрытых нейронов:", spHidden);
        addRow(form, "Шаг обучения (lr):", tfLr);
        addRow(form, "Дисконт (gamma):", tfGamma);
        addRow(form, "Начальный eps:", tfEpsStart);
        addRow(form, "Минимум eps:", tfEpsMin);
        addRow(form, "Затухание eps:", tfEpsDecay);
        addRow(form, "Эпох Self-Play:", spEpisodes);
        addRow(form, "Раундов в эпохе:", spRounds);
        addRow(form, "Seed Агента 1:", spSeed1);
        addRow(form, "Seed Агента 2:", spSeed2);

        JPanel btns = new JPanel(new GridLayout(2, 1, 6, 6));
        btns.setBorder(new EmptyBorder(8, 0, 8, 0));
        btnTrain = new JButton("Запустить обучение Self-Play");
        btnTrain.setBackground(COLOR_ACCENT);
        btnTrain.setForeground(Color.WHITE);
        btnTrain.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnTrain.setOpaque(true);
        btnTrain.setBorderPainted(false);
        btnTrain.addActionListener(e -> startTrainingAsync());

        btnResetParams = new JButton("Сбросить настройки (по курсовой)");
        btnResetParams.addActionListener(e -> {
            spMemory.setValue(2);
            spHidden.setValue(16);
            tfLr.setText("0.02");
            tfGamma.setText("0.90");
            tfEpsStart.setText("1.0");
            tfEpsMin.setText("0.02");
            tfEpsDecay.setText("0.998");
            spEpisodes.setValue(1500);
            spRounds.setValue(100);
            spSeed1.setValue(42);
            spSeed2.setValue(123);
        });
        btns.add(btnTrain);
        btns.add(btnResetParams);

        convergenceModel = new DefaultTableModel(
                new Object[]{"Эпоха", "eps", "Награда 1", "Награда 2", "Кооп 1, %", "Кооп 2, %"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblConv = new JTable(convergenceModel);
        tblConv.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JScrollPane convScroll = new JScrollPane(tblConv);
        convScroll.setBorder(new TitledBorder("Контрольные замеры"));
        convScroll.setPreferredSize(new Dimension(280, 220));

        left.add(form);
        left.add(btns);
        left.add(convScroll);
        root.add(left, BorderLayout.WEST);

        // Правая область графиков
        JPanel charts = new JPanel(new GridLayout(2, 1, 8, 8));
        rewardChart = new RewardChartPanel();
        coopChart = new CoopChartPanel();
        charts.add(rewardChart);
        charts.add(coopChart);
        root.add(charts, BorderLayout.CENTER);

        return root;
    }

    private void addRow(JPanel panel, String label, JComponent comp) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panel.add(lbl);
        panel.add(comp);
    }

    private void startTrainingAsync() {
        if (isTraining) {
            return;
        }
        final int memory, hidden, episodes, rounds;
        final long seed1, seed2;
        final double lr, gamma, epsStart, epsMin, epsDecay;
        try {
            memory = (Integer) spMemory.getValue();
            hidden = (Integer) spHidden.getValue();
            episodes = (Integer) spEpisodes.getValue();
            rounds = (Integer) spRounds.getValue();
            seed1 = ((Integer) spSeed1.getValue()).longValue();
            seed2 = ((Integer) spSeed2.getValue()).longValue();
            lr = Double.parseDouble(tfLr.getText().replace(',', '.').trim());
            gamma = Double.parseDouble(tfGamma.getText().replace(',', '.').trim());
            epsStart = Double.parseDouble(tfEpsStart.getText().replace(',', '.').trim());
            epsMin = Double.parseDouble(tfEpsMin.getText().replace(',', '.').trim());
            epsDecay = Double.parseDouble(tfEpsDecay.getText().replace(',', '.').trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Проверьте числовые поля параметров.", "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
            return;
        }

        isTraining = true;
        btnTrain.setEnabled(false);
        btnRunTournament.setEnabled(false);
        convergenceModel.setRowCount(0);
        rewardChart.clear();
        coopChart.clear();
        progressBar.setValue(0);
        lblStatus.setText("Идет обучение агентов Self-Play...");

        initAgentsFromParams(memory, hidden, lr, gamma, epsStart, epsMin, epsDecay, seed1, seed2);
        final DQNAgent a1 = this.trainedAgent1;
        final DQNAgent a2 = this.trainedAgent2;

        SwingWorker<Void, double[]> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                Tournament.trainSelfPlay(a1, a2, episodes, rounds, memory, "data/training_convergence.csv", 1,
                        (epoch, eps, r1, r2, c1, c2) -> publish(new double[]{epoch, eps, r1, r2, c1, c2}));
                return null;
            }

            @Override
            protected void process(List<double[]> chunks) {
                for (double[] d : chunks) {
                    int ep = (int) d[0];
                    double eps = d[1];
                    double r1 = d[2];
                    double r2 = d[3];
                    double c1 = d[4] * 100.0;
                    double c2 = d[5] * 100.0;

                    rewardChart.addPoint(ep, r1, r2);
                    coopChart.addPoint(ep, c1, c2, eps * 100.0);

                    if (ep == 1 || ep % 100 == 0 || ep == episodes) {
                        convergenceModel.addRow(new Object[]{
                                ep,
                                String.format(Locale.US, "%.4f", eps),
                                String.format(Locale.US, "%.2f", r1),
                                String.format(Locale.US, "%.2f", r2),
                                String.format(Locale.US, "%.1f%%", c1),
                                String.format(Locale.US, "%.1f%%", c2)
                        });
                    }
                    int pct = (int) Math.round(100.0 * ep / episodes);
                    progressBar.setValue(pct);
                }
                rewardChart.repaint();
                coopChart.repaint();
            }

            @Override
            protected void done() {
                isTraining = false;
                a1.setTraining(false);
                a2.setTraining(false);
                btnTrain.setEnabled(true);
                btnRunTournament.setEnabled(true);
                progressBar.setValue(100);
                lblStatus.setText("Обучение завершено (" + episodes + " эпох). CSV сохранен в data/training_convergence.csv");
                refreshPolicyInspector();
                resetInteractiveMatch();
            }
        };
        worker.execute();
    }

    // =========================================================================
    // ВКЛАДКА 2: КРУГОВОЙ ТУРНИР
    // =========================================================================
    private JPanel buildTournamentTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel topControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        topControls.setBorder(new TitledBorder("Участники кругового турнира"));

        cbAgent1 = new JCheckBox("Neural-Agent-1 (обученный)", true);
        cbAgent2 = new JCheckBox("Neural-Agent-2", false);
        cbTft = new JCheckBox("Tit-for-Tat", true);
        cbAllD = new JCheckBox("Always Defect", true);
        cbAllC = new JCheckBox("Always Cooperate", true);
        cbRandom = new JCheckBox("Random", true);
        spTourRounds = new JSpinner(new SpinnerNumberModel(200, 20, 2000, 20));
        btnRunTournament = new JButton("Провести круговой турнир");
        btnRunTournament.setBackground(COLOR_ACCENT);
        btnRunTournament.setForeground(Color.WHITE);
        btnRunTournament.setOpaque(true);
        btnRunTournament.setBorderPainted(false);
        btnRunTournament.addActionListener(e -> runTournamentAction());

        topControls.add(cbAgent1);
        topControls.add(cbAgent2);
        topControls.add(cbTft);
        topControls.add(cbAllD);
        topControls.add(cbAllC);
        topControls.add(cbRandom);
        topControls.add(new JLabel("Раундов в матче:"));
        topControls.add(spTourRounds);
        topControls.add(btnRunTournament);
        root.add(topControls, BorderLayout.NORTH);

        matchesModel = new DefaultTableModel(
                new Object[]{"Игрок 1", "Игрок 2", "Счет И1", "Счет И2", "Кооп И1", "Кооп И2"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblMatches = new JTable(matchesModel);
        tblMatches.setRowHeight(24);
        JScrollPane spMatches = new JScrollPane(tblMatches);
        spMatches.setBorder(new TitledBorder("Протокол парных матчей"));

        standingsModel = new DefaultTableModel(
                new Object[]{"Место", "Стратегия", "Средний балл"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblStandings = new JTable(standingsModel);
        tblStandings.setRowHeight(24);
        JScrollPane spStandings = new JScrollPane(tblStandings);
        spStandings.setBorder(new TitledBorder("Итоговый рейтинг"));
        spStandings.setPreferredSize(new Dimension(340, 220));

        standingsBarPanel = new StandingsBarPanel();

        JPanel rightPanel = new JPanel(new BorderLayout(8, 8));
        rightPanel.setPreferredSize(new Dimension(420, 0));
        rightPanel.add(spStandings, BorderLayout.NORTH);
        rightPanel.add(standingsBarPanel, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, spMatches, rightPanel);
        split.setResizeWeight(0.58);
        root.add(split, BorderLayout.CENTER);
        return root;
    }

    private void runTournamentAction() {
        List<Agent> participants = new ArrayList<>();
        if (cbAgent1.isSelected()) participants.add(trainedAgent1);
        if (cbAgent2.isSelected()) participants.add(trainedAgent2);
        if (cbTft.isSelected()) participants.add(new ClassicalStrategies.TitForTat());
        if (cbAllD.isSelected()) participants.add(new ClassicalStrategies.AlwaysDefect());
        if (cbAllC.isSelected()) participants.add(new ClassicalStrategies.AlwaysCooperate());
        if (cbRandom.isSelected()) participants.add(new ClassicalStrategies.RandomAgent(999L));

        if (participants.size() < 2) {
            JOptionPane.showMessageDialog(this, "Выберите минимум двух участников турнира.", "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int rounds = (Integer) spTourRounds.getValue();
        List<Tournament.MatchResult> results = Tournament.runRoundRobin(
                participants, rounds, currentMemoryLength,
                "data/tournament_matches.csv", "data/tournament_standings.csv");

        matchesModel.setRowCount(0);
        Map<String, Double> sums = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Agent a : participants) {
            sums.put(a.getName(), 0.0);
            counts.put(a.getName(), 0);
        }

        for (Tournament.MatchResult r : results) {
            matchesModel.addRow(new Object[]{
                    r.agent1().getName(),
                    r.agent2().getName(),
                    String.format(Locale.US, "%.2f", r.avgReward1()),
                    String.format(Locale.US, "%.2f", r.avgReward2()),
                    String.format(Locale.US, "%.1f%%", r.coopRate1() * 100),
                    String.format(Locale.US, "%.1f%%", r.coopRate2() * 100)
            });
            sums.put(r.agent1().getName(), sums.get(r.agent1().getName()) + r.avgReward1());
            counts.put(r.agent1().getName(), counts.get(r.agent1().getName()) + 1);
            sums.put(r.agent2().getName(), sums.get(r.agent2().getName()) + r.avgReward2());
            counts.put(r.agent2().getName(), counts.get(r.agent2().getName()) + 1);
        }

        List<Map.Entry<String, Double>> ranking = new ArrayList<>();
        for (String name : sums.keySet()) {
            ranking.add(Map.entry(name, sums.get(name) / counts.get(name)));
        }
        ranking.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        standingsModel.setRowCount(0);
        for (int i = 0; i < ranking.size(); i++) {
            standingsModel.addRow(new Object[]{
                    i + 1,
                    ranking.get(i).getKey(),
                    String.format(Locale.US, "%.2f", ranking.get(i).getValue())
            });
        }
        standingsBarPanel.setData(ranking);
        standingsBarPanel.repaint();
        lblStatus.setText("Турнир завершен. Результаты сохранены в data/tournament_matches.csv и data/tournament_standings.csv");
    }

    // =========================================================================
    // ВКЛАДКА 3: ИНТЕРАКТИВНЫЙ МАТЧ (ИГРОК VS АГЕНТ)
    // =========================================================================
    private JPanel buildInteractivePlayTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        top.setBorder(new TitledBorder("Выбор соперника"));
        cmbOpponent = new JComboBox<>(new String[]{
                "Neural-Agent-1 (DQN)",
                "Neural-Agent-2 (DQN)",
                "Tit-for-Tat (Око за око)",
                "Always Defect (Всегда предает)",
                "Always Cooperate (Всегда сотрудничает)",
                "Random (Случайный)"
        });
        btnNewMatch = new JButton("Начать новый матч");
        btnNewMatch.addActionListener(e -> resetInteractiveMatch());
        top.add(new JLabel("Соперник:"));
        top.add(cmbOpponent);
        top.add(btnNewMatch);
        root.add(top, BorderLayout.NORTH);

        JPanel centerLeft = new JPanel(new BorderLayout(8, 8));
        centerLeft.setPreferredSize(new Dimension(430, 0));

        // Матрица выплат и счет
        JPanel infoBox = new JPanel(new GridLayout(6, 1, 6, 6));
        infoBox.setBorder(new TitledBorder("Текущий матч"));
        lblRoundInfo = new JLabel("Раунд: 0");
        lblRoundInfo.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblHumanScore = new JLabel("Ваш счет: 0.0 (ср. 0.00)");
        lblAiScore = new JLabel("Счет соперника: 0.0 (ср. 0.00)");
        lblLastMove = new JLabel("Последний ход: —");
        lblQValues = new JLabel("Прогноз нейросети Q(s): C = — | D = —");
        lblQValues.setForeground(COLOR_AGENT1);

        JLabel matrixHint = new JLabel("Матрица выплат: (C,C)=3:3 | (D,C)=5:0 | (C,D)=0:5 | (D,D)=1:1");
        matrixHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        matrixHint.setForeground(Color.DARK_GRAY);

        infoBox.add(lblRoundInfo);
        infoBox.add(lblHumanScore);
        infoBox.add(lblAiScore);
        infoBox.add(lblLastMove);
        infoBox.add(lblQValues);
        infoBox.add(matrixHint);

        JPanel actionPanel = new JPanel(new GridLayout(1, 2, 12, 12));
        actionPanel.setBorder(new TitledBorder("Ваш ход"));
        btnCooperate = new JButton("Сотрудничать (C)");
        btnCooperate.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnCooperate.setBackground(new Color(46, 125, 50));
        btnCooperate.setForeground(Color.WHITE);
        btnCooperate.setOpaque(true);
        btnCooperate.setBorderPainted(false);
        btnCooperate.setPreferredSize(new Dimension(180, 60));
        btnCooperate.addActionListener(e -> playInteractiveRound(Action.COOPERATE));

        btnDefect = new JButton("Предать (D)");
        btnDefect.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnDefect.setBackground(new Color(198, 40, 40));
        btnDefect.setForeground(Color.WHITE);
        btnDefect.setOpaque(true);
        btnDefect.setBorderPainted(false);
        btnDefect.setPreferredSize(new Dimension(180, 60));
        btnDefect.addActionListener(e -> playInteractiveRound(Action.DEFECT));

        actionPanel.add(btnCooperate);
        actionPanel.add(btnDefect);

        centerLeft.add(infoBox, BorderLayout.CENTER);
        centerLeft.add(actionPanel, BorderLayout.SOUTH);

        playHistoryModel = new DefaultTableModel(
                new Object[]{"Раунд", "Ваш ход", "Ход агента", "Вы получили", "Агент получил"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblPlay = new JTable(playHistoryModel);
        tblPlay.setRowHeight(24);
        JScrollPane playScroll = new JScrollPane(tblPlay);
        playScroll.setBorder(new TitledBorder("История раундов"));

        root.add(centerLeft, BorderLayout.WEST);
        root.add(playScroll, BorderLayout.CENTER);
        return root;
    }

    private void resetInteractiveMatch() {
        playEnv = new GameEnvironment(currentMemoryLength);
        playRound = 0;
        humanScore = 0;
        aiScore = 0;
        playHistoryModel.setRowCount(0);

        int idx = cmbOpponent.getSelectedIndex();
        playOpponent = switch (idx) {
            case 0 -> {
                trainedAgent1.setTraining(false);
                yield trainedAgent1;
            }
            case 1 -> {
                trainedAgent2.setTraining(false);
                yield trainedAgent2;
            }
            case 2 -> new ClassicalStrategies.TitForTat();
            case 3 -> new ClassicalStrategies.AlwaysDefect();
            case 4 -> new ClassicalStrategies.AlwaysCooperate();
            default -> new ClassicalStrategies.RandomAgent(999L);
        };
        playOpponent.reset();

        lblRoundInfo.setText("Раунд: 0 | Соперник: " + playOpponent.getName());
        lblHumanScore.setText("Ваш счет: 0.0 (ср. 0.00)");
        lblAiScore.setText("Счет соперника: 0.0 (ср. 0.00)");
        lblLastMove.setText("Последний ход: выберите действие (C или D)");
        updateQPreviewLabel();
    }

    private void playInteractiveRound(Action humanAction) {
        State aiState = playEnv.getStateAgent2();
        Action aiAction = playOpponent.act(aiState);

        GameEnvironment.StepResult step = playEnv.step(humanAction, aiAction);
        playOpponent.update(aiState, aiAction, step.reward2(), step.nextState2());

        playRound++;
        humanScore += step.reward1();
        aiScore += step.reward2();

        lblRoundInfo.setText("Раунд: " + playRound + " | Соперник: " + playOpponent.getName());
        lblHumanScore.setText(String.format(Locale.US, "Ваш счет: %.1f (ср. %.2f)", humanScore, humanScore / playRound));
        lblAiScore.setText(String.format(Locale.US, "Счет соперника: %.1f (ср. %.2f)", aiScore, aiScore / playRound));
        lblLastMove.setText("Ходы: Вы [" + humanAction.getDescription() + "] — Агент [" + aiAction.getDescription() + "]");

        playHistoryModel.insertRow(0, new Object[]{
                playRound,
                humanAction.getDescription(),
                aiAction.getDescription(),
                String.format(Locale.US, "+%.0f", step.reward1()),
                String.format(Locale.US, "+%.0f", step.reward2())
        });
        updateQPreviewLabel();
    }

    private void updateQPreviewLabel() {
        if (playOpponent instanceof DQNAgent dqn) {
            double[] q = dqn.getNetwork().forward(playEnv.getStateAgent2().getFeatures());
            String best = q[0] >= q[1] ? "C (Сотрудн.)" : "D (Предать)";
            lblQValues.setText(String.format(Locale.US, "Оценка нейросети Q(s): C = %.3f | D = %.3f -> %s", q[0], q[1], best));
        } else {
            lblQValues.setText("Оценка Q(s) доступна для нейросетевых агентов (DQN)");
        }
    }

    // =========================================================================
    // ВКЛАДКА 4: ИНСПЕКТОР Q-СЕТИ
    // =========================================================================
    private JPanel buildPolicyTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new BorderLayout());
        lblPolicySummary = new JLabel("Политика Neural-Agent-1 по состояниям памяти:");
        JButton btnRefresh = new JButton("Обновить таблицу Q-значений");
        btnRefresh.addActionListener(e -> refreshPolicyInspector());
        top.add(lblPolicySummary, BorderLayout.CENTER);
        top.add(btnRefresh, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        qPolicyModel = new DefaultTableModel(
                new Object[]{"#", "История состояний (мой ход, ход оппонента)", "Q(s, COOPERATE)", "Q(s, DEFECT)", "Выбор агента"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tbl = new JTable(qPolicyModel);
        tbl.setRowHeight(24);
        root.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return root;
    }

    private void refreshPolicyInspector() {
        qPolicyModel.setRowCount(0);
        int dims = currentMemoryLength * 2;
        int totalStates = 1 << Math.min(dims, 6); // не более 64 строк для наглядности

        int coopChoices = 0;
        for (int mask = 0; mask < totalStates; mask++) {
            double[] feat = new double[dims];
            StringBuilder desc = new StringBuilder();
            for (int r = 0; r < currentMemoryLength; r++) {
                int myBit = (mask >> (2 * r)) & 1;
                int oppBit = (mask >> (2 * r + 1)) & 1;
                if (2 * r < dims) feat[2 * r] = myBit;
                if (2 * r + 1 < dims) feat[2 * r + 1] = oppBit;
                if (r > 0) desc.append("; ");
                desc.append("t-").append(r + 1).append(": (")
                        .append(myBit == 0 ? "C" : "D").append(",")
                        .append(oppBit == 0 ? "C" : "D").append(")");
            }
            double[] q = trainedAgent1.getNetwork().forward(feat);
            boolean chooseCoop = q[0] > q[1];
            if (chooseCoop) coopChoices++;
            qPolicyModel.addRow(new Object[]{
                    mask + 1,
                    desc.toString(),
                    String.format(Locale.US, "%.4f", q[0]),
                    String.format(Locale.US, "%.4f", q[1]),
                    chooseCoop ? "COOPERATE (C)" : "DEFECT (D)"
            });
        }
        lblPolicySummary.setText(String.format(
                "Политика Neural-Agent-1 (память M=%d): показано %d состояний, выбор C в %d, выбор D в %d",
                currentMemoryLength, totalStates, coopChoices, totalStates - coopChoices));
    }

    // =========================================================================
    // КАСТОМНЫЕ ПАНЕЛИ ГРАФИКОВ (JAVA 2D, БЕЗ СТОРОННИХ БИБЛИОТЕК)
    // =========================================================================
    private static class RewardChartPanel extends JPanel {
        private final List<Integer> epochs = new ArrayList<>();
        private final List<Double> r1 = new ArrayList<>();
        private final List<Double> r2 = new ArrayList<>();

        RewardChartPanel() {
            setBackground(Color.WHITE);
            setBorder(new TitledBorder("Динамика сходимости средних наград (Self-Play)"));
        }

        void clear() {
            epochs.clear();
            r1.clear();
            r2.clear();
            repaint();
        }

        void addPoint(int ep, double v1, double v2) {
            epochs.add(ep);
            r1.add(v1);
            r2.add(v2);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int padL = 52, padR = 24, padT = 28, padB = 34;
            int w = Math.max(10, getWidth() - padL - padR);
            int h = Math.max(10, getHeight() - padT - padB);

            drawGridY(g2, padL, padT, w, h, 0.0, 5.2, 1.0);
            drawRefLine(g2, padL, padT, w, h, 3.0, 0.0, 5.2, new Color(46, 125, 50), "Парето-оптимум (3.0)");
            drawRefLine(g2, padL, padT, w, h, 1.0, 0.0, 5.2, new Color(180, 40, 40), "Равновесие Нэша (1.0)");

            if (epochs.size() >= 2) {
                int maxEp = Math.max(1, epochs.get(epochs.size() - 1));
                drawSeries(g2, padL, padT, w, h, epochs, r1, maxEp, 5.2, COLOR_AGENT1, 2.0f);
                drawSeries(g2, padL, padT, w, h, epochs, r2, maxEp, 5.2, COLOR_AGENT2, 2.0f);
                drawXAxisLabels(g2, padL, padT, w, h, maxEp);
            } else {
                g2.setColor(Color.GRAY);
                g2.drawString("Нажмите «Запустить обучение Self-Play» для построения кривой", padL + 20, padT + h / 2);
            }

            drawLegend(g2, getWidth() - 250, 22, new String[]{"Агент 1", "Агент 2"}, new Color[]{COLOR_AGENT1, COLOR_AGENT2});
            g2.dispose();
        }
    }

    private static class CoopChartPanel extends JPanel {
        private final List<Integer> epochs = new ArrayList<>();
        private final List<Double> c1 = new ArrayList<>();
        private final List<Double> c2 = new ArrayList<>();
        private final List<Double> eps = new ArrayList<>();

        CoopChartPanel() {
            setBackground(Color.WHITE);
            setBorder(new TitledBorder("Уровень кооперации (%) и затухание параметра разведки ε (%)"));
        }

        void clear() {
            epochs.clear();
            c1.clear();
            c2.clear();
            eps.clear();
            repaint();
        }

        void addPoint(int ep, double v1, double v2, double ePct) {
            epochs.add(ep);
            c1.add(v1);
            c2.add(v2);
            eps.add(ePct);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int padL = 52, padR = 24, padT = 28, padB = 34;
            int w = Math.max(10, getWidth() - padL - padR);
            int h = Math.max(10, getHeight() - padT - padB);

            drawGridY(g2, padL, padT, w, h, 0.0, 105.0, 25.0);

            if (epochs.size() >= 2) {
                int maxEp = Math.max(1, epochs.get(epochs.size() - 1));
                drawSeries(g2, padL, padT, w, h, epochs, c1, maxEp, 105.0, COLOR_AGENT1, 1.8f);
                drawSeries(g2, padL, padT, w, h, epochs, c2, maxEp, 105.0, COLOR_AGENT2, 1.8f);
                drawSeries(g2, padL, padT, w, h, epochs, eps, maxEp, 105.0, COLOR_EPS, 2.2f);
                drawXAxisLabels(g2, padL, padT, w, h, maxEp);
            } else {
                g2.setColor(Color.GRAY);
                g2.drawString("График заполнится автоматически во время обучения", padL + 20, padT + h / 2);
            }

            drawLegend(g2, getWidth() - 320, 22,
                    new String[]{"Кооп 1", "Кооп 2", "Epsilon"},
                    new Color[]{COLOR_AGENT1, COLOR_AGENT2, COLOR_EPS});
            g2.dispose();
        }
    }

    private static class StandingsBarPanel extends JPanel {
        private List<Map.Entry<String, Double>> data = List.of();

        StandingsBarPanel() {
            setBackground(Color.WHITE);
            setBorder(new TitledBorder("Сравнительная гистограмма среднего балла"));
        }

        void setData(List<Map.Entry<String, Double>> data) {
            this.data = data;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (data.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.drawString("Нажмите «Провести круговой турнир»", 24, getHeight() / 2);
                g2.dispose();
                return;
            }

            int padL = 135, padR = 55, padT = 28, padB = 18;
            int w = Math.max(20, getWidth() - padL - padR);
            int h = Math.max(20, getHeight() - padT - padB);
            int rowH = Math.max(22, h / data.size());

            for (int i = 0; i < data.size(); i++) {
                String name = data.get(i).getKey();
                double val = data.get(i).getValue();
                int y = padT + i * rowH + 4;
                int barH = Math.max(14, rowH - 12);
                int barW = (int) Math.round((val / 3.5) * w);
                barW = Math.min(w, Math.max(2, barW));

                g2.setColor(Color.DARK_GRAY);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g2.drawString(name, 12, y + barH / 2 + 4);

                g2.setColor(name.startsWith("Neural") ? COLOR_AGENT1 : new Color(120, 144, 156));
                g2.fillRoundRect(padL, y, barW, barH, 6, 6);

                g2.setColor(Color.BLACK);
                g2.drawString(String.format(Locale.US, "%.2f", val), padL + barW + 6, y + barH / 2 + 4);
            }
            g2.dispose();
        }
    }

    private static void drawGridY(Graphics2D g2, int padL, int padT, int w, int h, double minY, double maxY, double step) {
        g2.setColor(new Color(232, 236, 242));
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        for (double v = minY; v <= maxY + 1e-6; v += step) {
            int y = padT + h - (int) Math.round((v - minY) / (maxY - minY) * h);
            g2.setColor(new Color(232, 236, 242));
            g2.drawLine(padL, y, padL + w, y);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(String.format(Locale.US, step >= 10 ? "%.0f" : "%.1f", v), 8, y + 4);
        }
        g2.setColor(new Color(180, 185, 195));
        g2.drawRect(padL, padT, w, h);
    }

    private static void drawRefLine(Graphics2D g2, int padL, int padT, int w, int h,
                                    double val, double minY, double maxY, Color col, String label) {
        int y = padT + h - (int) Math.round((val - minY) / (maxY - minY) * h);
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{5, 4}, 0));
        g2.setColor(col);
        g2.drawLine(padL, y, padL + w, y);
        g2.setStroke(old);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2.drawString(label, padL + 8, y - 4);
    }

    private static void drawSeries(Graphics2D g2, int padL, int padT, int w, int h,
                                   List<Integer> xs, List<Double> ys, int maxX, double maxY, Color col, float width) {
        Path2D path = new Path2D.Double();
        int step = Math.max(1, xs.size() / 450); // прореживание для быстрого рендера
        for (int i = 0; i < xs.size(); i += step) {
            double x = padL + (xs.get(i) / (double) maxX) * w;
            double y = padT + h - Math.min(1.0, Math.max(0.0, ys.get(i) / maxY)) * h;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        int last = xs.size() - 1;
        double lx = padL + (xs.get(last) / (double) maxX) * w;
        double ly = padT + h - Math.min(1.0, Math.max(0.0, ys.get(last) / maxY)) * h;
        path.lineTo(lx, ly);

        g2.setColor(col);
        g2.setStroke(new BasicStroke(width));
        g2.draw(path);
    }

    private static void drawXAxisLabels(Graphics2D g2, int padL, int padT, int w, int h, int maxEp) {
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        int ticks = 5;
        for (int i = 0; i <= ticks; i++) {
            int ep = (int) Math.round(maxEp * (i / (double) ticks));
            int x = padL + (int) Math.round(w * (i / (double) ticks));
            g2.drawString(String.valueOf(ep), Math.max(padL, x - 12), padT + h + 16);
        }
    }

    private static void drawLegend(Graphics2D g2, int x, int y, String[] names, Color[] colors) {
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        int curX = x;
        for (int i = 0; i < names.length; i++) {
            g2.setColor(colors[i]);
            g2.fillRect(curX, y - 8, 12, 4);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(names[i], curX + 16, y - 3);
            curX += 78;
        }
    }
}
