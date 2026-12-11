package org.t13.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.*;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.t13.app.entity.Customer;
import org.t13.app.repository.CustomerRepository;

@Configuration
@EnableJdbcJobRepository
public class BatchConfig {

    private static final Logger log = LoggerFactory.getLogger(BatchConfig.class);
    private final JobRepository jobRepository;

    public BatchConfig(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Bean
    @StepScope
    public FlatFileItemReader<Customer> reader(
            @Value("#{jobParameters['filePath']}") String filePath) {
        return new FlatFileItemReaderBuilder<Customer>()
                .name("customerItemReader")
                .resource(new FileSystemResource(filePath))
                .delimited()
                .names("firstName", "lastName", "email")
                .targetType(Customer.class)
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<Customer, Customer> customerUpsertProcessor(CustomerRepository repository) {
        return customer -> repository.findByEmail(customer.getEmail())
                .map(existing -> {
                    log.info("Updating existing customer with email: {}", customer.getEmail());
                    existing.setFirstName(customer.getFirstName());
                    existing.setLastName(customer.getLastName());
                    return existing;
                })
                .orElse(customer);
    }

    @Bean
    @StepScope
    public RepositoryItemWriter<Customer> writer(CustomerRepository repository) {
        RepositoryItemWriter<Customer> writer = new RepositoryItemWriter<>(repository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public Step customerStep(JobRepository jobRepository,
                      FlatFileItemReader<Customer> reader, ItemProcessor<Customer, Customer> customerUpsertProcessor,
                      RepositoryItemWriter<Customer> writer) {

        return new StepBuilder("customerStep", jobRepository)
                .<Customer, Customer>chunk(10)
                .reader(reader)
                .processor(customerUpsertProcessor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job importCustomerJob(JobRepository jobRepository, Step customerStep) {
        return new JobBuilder("importCustomerJob", jobRepository)
                .flow(customerStep)
                .end()
                .build();
    }
}