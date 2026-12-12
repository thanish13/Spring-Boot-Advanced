package org.t13.app.job;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.t13.app.entity.Customer;
import org.t13.app.repository.CustomerRepository;

@Slf4j
@Component
public class CustomerJobBuilder {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final CustomerRepository customerRepository;

    public CustomerJobBuilder(
            JobRepository jobRepository,
            @Qualifier("jpaTransactionManager") PlatformTransactionManager transactionManager,
            CustomerRepository customerRepository) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.customerRepository = customerRepository;
    }

    public Job buildImportCustomerJob(String filePath) {
        FlatFileItemReader<Customer> reader = new FlatFileItemReaderBuilder<Customer>()
                .name("customerItemReader")
                .resource(new FileSystemResource(filePath))
                .saveState(false)
                .delimited()
                .names("firstName", "lastName", "email")
                .targetType(Customer.class)
                .build();

        ItemProcessor<Customer, Customer> processor = customer ->
                customerRepository.findByEmail(customer.getEmail())
                        .map(existing -> {
                            log.info("Updating existing customer with email: {}", customer.getEmail());
                            existing.setFirstName(customer.getFirstName());
                            existing.setLastName(customer.getLastName());
                            return existing;
                        })
                        .orElse(customer);

        RepositoryItemWriter<Customer> writer = new RepositoryItemWriter<>(customerRepository);
        writer.setMethodName("save");

        Step customerStep = new StepBuilder("customerStep", jobRepository)
                .<Customer, Customer>chunk(10)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();

        return new JobBuilder("importCustomerJob", jobRepository)
                .start(customerStep)
                .build();
    }

}
