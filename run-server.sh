#!/bin/bash

echo "Запуск сервера эквайринга..."

cd pos-server
mvn exec:java -Dexec.mainClass="com.pos.server.ProcessingServer" -Dexec.args="8080"

