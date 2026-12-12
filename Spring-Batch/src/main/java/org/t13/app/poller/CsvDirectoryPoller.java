package org.t13.app.poller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.t13.app.job.CustomerJobBuilder;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Component
public class CsvDirectoryPoller {

    private static final Logger log = LoggerFactory.getLogger(CsvDirectoryPoller.class);
    private final JobOperator jobOperator;
    private final CustomerJobBuilder builder;

    // Use an external folder outside src/main/resources
    private final Path inputDir = Paths.get("C:\\Users\\thani_k\\Downloads\\batch-input");

    // Tracks the last processed timestamp for each file
    private final Map<Path, FileTime> processedTimestamps = new ConcurrentHashMap<>();

    public CsvDirectoryPoller(JobOperator jobOperator, CustomerJobBuilder builder) {
        this.jobOperator = jobOperator;
        this.builder = builder;
    }

    @Scheduled(fixedDelay = 50000)
    public void pollDirectory() throws Exception {
        if (!Files.exists(inputDir)) {
            Files.createDirectories(inputDir);
            return;
        }

        try (Stream<Path> files = Files.list(inputDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".csv")).toList()) {
                if (shouldProcess(file)) {
                    launchFile(file);
                }
            }
        }
    }

    private boolean shouldProcess(Path file) throws IOException, InterruptedException {
        if (!Files.isRegularFile(file) || Files.size(file) == 0) {
            return false; // Skip empty or truncated files
        }

        FileTime currentModified = Files.getLastModifiedTime(file);
        FileTime lastProcessed = processedTimestamps.get(file);

        // Skip if the file hasn't changed since the last job
        if (lastProcessed != null && currentModified.compareTo(lastProcessed) <= 0) {
            return false;
        }

        // Wait 300ms to ensure Windows/editor has finished flushing the file
        long initialSize = Files.size(file);
        Thread.sleep(300);
        if (Files.size(file) != initialSize || Files.size(file) == 0) {
            return false; // File is still being written; pick it up on the next poll
        }

        processedTimestamps.put(file, Files.getLastModifiedTime(file));
        return true;
    }

    private void launchFile(Path file) throws Exception {
        String absolutePath = file.toAbsolutePath().toString();
        var params = new JobParametersBuilder()
                .addString("filePath", absolutePath, false)
                .addString("pollId", UUID.randomUUID().toString(), true)
                .toJobParameters();

        log.info("Launching importCustomerJob for updated file: {}", file.getFileName());
        Job job = builder.buildImportCustomerJob(absolutePath);
        jobOperator.start(job, params);
    }

}
