# Проверка столицы без игры

Из корня репозитория:

    P=src/main/java/ru/death/chaosshard/structure/bp
    mkdir -p /tmp/cap && javac -encoding UTF-8 -d /tmp/cap $P/Blueprint*.java $P/Capital*.java docs/stroyki/CapitalPreview.java
    java -Djava.awt.headless=true -Dstdout.encoding=UTF-8 -cp /tmp/cap CapitalPreview /tmp/cap

Печатает замечания (`BlueprintCheck`: пустоты в стенах, дыры, недоступные комнаты, стража и сундуки) и рисует картинки.
