package org.t13.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.*;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.JobOperatorFactoryBean;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.t13.app.entity.Customer;
import org.t13.app.repository.CustomerRepository;
import org.springframework.batch.core.scope.StepScope;

@Configuration
public class BatchConfig {

    private static final Logger log = LoggerFactory.getLogger(BatchConfig.class);

    @Bean
    public static StepScope stepScope() {
        StepScope stepScope = new StepScope();
        stepScope.setAutoProxy(false);
        return stepScope;
    }

    @Bean
    @org.springframework.batch.core.configuration.annotation.StepScope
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
    @org.springframework.batch.core.configuration.annotation.StepScope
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
    @org.springframework.batch.core.configuration.annotation.StepScope
    public RepositoryItemWriter<Customer> writer(CustomerRepository repository) {
        RepositoryItemWriter<Customer> writer = new RepositoryItemWriter<>(repository);
        log.info("Configured RepositoryItemWriter for CustomerRepository");
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public Step customerStep(JobRepository jobRepository,
                      @Qualifier("jpaTransactionManager") PlatformTransactionManager transactionManager,
                      FlatFileItemReader<Customer> reader, ItemProcessor<Customer, Customer> customerUpsertProcessor,
                      RepositoryItemWriter<Customer> writer) {

        return new StepBuilder("customerStep", jobRepository)
                .<Customer, Customer>chunk(10)
                .transactionManager(transactionManager)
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

    @Bean
    public JobOperatorFactoryBean jobOperator(JobRepository jobRepository) {
        JobOperatorFactoryBean factoryBean = new JobOperatorFactoryBean();
        factoryBean.setJobRepository(jobRepository);
        factoryBean.setTaskExecutor(new SimpleAsyncTaskExecutor());
        return factoryBean;
    }

}