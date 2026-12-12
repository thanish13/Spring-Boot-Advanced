package org.t13.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.*;
import java.util.UUID;
import java.util.stream.Stream;

@Component
public class CsvDirectoryPoller {

    private static final Logger log = LoggerFactory.getLogger(CsvDirectoryPoller.class);
    private static final int MAX_LAUNCH_ATTEMPTS = 3;
    private final JobOperator jobOperator;
    private final Job importCustomerJob;
    private final Path inputDir = Paths.get("C:\\Users\\thani_k\\Downloads\\Projects\\Spring-Boot-Advanced\\Spring-Batch\\src\\main\\resources");

    public CsvDirectoryPoller(JobOperator jobOperator, Job importCustomerJob) {
        this.jobOperator = jobOperator;
        this.importCustomerJob = importCustomerJob;
    }

    @Scheduled(fixedDelay = 50000)
    public void pollDirectory() throws Exception {
        if (!Files.exists(inputDir)) {
            log.info("Input directory does not exist: {}", inputDir.toAbsolutePath());
            return;
        }

        log.info("Polling directory: {}", inputDir.toAbsolutePath());
        try (Stream<Path> files = Files.list(inputDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".csv")).toList()) {
                launchFile(file);
            }
        }
    }

    private void launchFile(Path file) throws Exception {
        for (int attempt = 1; attempt <= MAX_LAUNCH_ATTEMPTS; attempt++) {
            var params = new JobParametersBuilder()
                    .addString("filePath", file.toAbsolutePath().toString(), false)
                    .addString("pollId", UUID.randomUUID().toString(), true)
                    .toJobParameters();

            try {
                jobOperator.start(importCustomerJob, params);
                return;
            } catch (JobInstanceAlreadyCompleteException exception) {
                if (attempt == MAX_LAUNCH_ATTEMPTS) {
                    log.error("Could not launch CSV import for {} after {} attempts because job instances already exist",
                            file, MAX_LAUNCH_ATTEMPTS, exception);
                    return;
                }
                log.warn("Job instance already exists for {}; retrying with new parameters (attempt {}/{})",
                        file, attempt + 1, MAX_LAUNCH_ATTEMPTS);
            }
        }
    }
}
