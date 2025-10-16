#!/bin/bash

echo "Запуск POS-терминала..."

cd pos-client
mvn exec:java -Dexec.mainClass="com.pos.client.PosTerminal"

