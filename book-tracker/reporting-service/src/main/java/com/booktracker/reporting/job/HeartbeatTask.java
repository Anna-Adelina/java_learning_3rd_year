package com.booktracker.reporting.job;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class HeartbeatTask {

    @Value("${instance.name:local}")
    private String instanceName;

    // lockAtLeastFor трохи менший за інтервал: за 15 с у всьому кластері виконується рівно один запуск
    // lockAtMostFor: «запобіжник», якщо інстанс помре посеред виконання
    @Scheduled(fixedDelayString = "${app.heartbeat.interval-ms:15000}")
    @SchedulerLock(name = "heartbeatTask", lockAtMostFor = "PT1M", lockAtLeastFor = "PT14S")
    public void run() {
        log.info("Heartbeat task is running on instance '{}'", instanceName);
    }
}