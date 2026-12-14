# Многоагентная система нейросетевого Q-обучения (Java 21)

Программный комплекс моделирования Итерационной дилеммы заключенного (Iterated Prisoner's Dilemma) с памятью ходов на базе нейросетевого Q-обучения (Deep Q-Learning) без использования сторонних библиотек машинного обучения.

Проект выполнен в рамках курсовой работы по направлению **09.03.03 Прикладная информатика** (КубГУ, ФКТИПМ).

## Архитектура проекта

Пакет `ru.kubsu.gametheory`:
- `Action.java` — перечисление действий агента (`COOPERATE`, `DEFECT`).
- `Agent.java` — базовый интерфейс участника игры (`act`, `update`, `reset`).
- `State.java` — вектор состояния с историей последних `M` раундов.
- `NeuralNetwork.java` — полносвязная двухслойная нейронная сеть (ReLU, инициализация Ксавье, SGD + Backpropagation).
- `GameEnvironment.java` — игровая среда дилеммы заключенного (`R=3`, `T=5`, `P=1`, `S=0`).
- `DQNAgent.java` — агент глубокого Q-обучения с ε-жадной стратегией.
- `ClassicalStrategies.java` — классические эвристики (`TitForTat`, `AlwaysDefect`, `AlwaysCooperate`, `RandomAgent`).
- `Tournament.java` — симуляция обучения в режиме Self-Play, круговой турнир и экспорт метрик в CSV.
- `Main.java` — точка входа, запуск эксперимента (1500 эпох Self-Play + круговой турнир).

## Требования и запуск

- **JDK 21+** (чистая Java SE, внешние зависимости не требуются).

### Компиляция и запуск из консоли:

```bash
mkdir bin
javac -encoding UTF-8 -d bin src/main/java/ru/kubsu/gametheory/*.java
java -Dfile.encoding=UTF-8 -cp bin ru.kubsu.gametheory.Main
```

На Windows также можно запустить скрипт `run.bat`.

После завершения работы в папке `data/` сохраняются CSV-отчёты:
- `training_convergence.csv` — динамика наград, уровня кооперации и параметра ε за 1500 эпох;
- `tournament_matches.csv` — результаты всех матчей кругового турнира;
- `tournament_standings.csv` — итоговый рейтинг стратегий.
