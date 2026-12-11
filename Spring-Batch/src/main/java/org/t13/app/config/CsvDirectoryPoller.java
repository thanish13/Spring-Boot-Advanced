package org.t13.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.*;
import java.util.stream.Stream;

@Component
public class CsvDirectoryPoller {

    private static final Logger log = LoggerFactory.getLogger(CsvDirectoryPoller.class);
    private final JobOperator jobOperator;
    private final Job importCustomerJob;
    private final Path inputDir = Paths.get("C:\\Users\\thani_k\\Downloads\\Projects\\Spring-Boot-Advanced\\Spring-Batch\\src\\main\\resources");

    public CsvDirectoryPoller(JobOperator jobOperator, Job importCustomerJob) {
        this.jobOperator = jobOperator;
        this.importCustomerJob = importCustomerJob;
    }

    @Scheduled(fixedDelay = 5000) // Runs 30 seconds after previous poll finishes
    public void pollDirectory() throws Exception {
        if (!Files.exists(inputDir)) {
            log.info("Input directory does not exist: {}", inputDir.toAbsolutePath());
            return;
        }

        log.info("Polling directory: {}", inputDir.toAbsolutePath());
        try (Stream<Path> files = Files.list(inputDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".csv")).toList()) {
                var params = new JobParametersBuilder()
                        .addString("filePath", file.toAbsolutePath().toString())
                        .addLong("timestamp", System.currentTimeMillis())
                        .toJobParameters();

                jobOperator.start(importCustomerJob, params);
            }
        }
    }
}

