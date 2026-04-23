package com.practice.config;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.LineMapper;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.infrastructure.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.infrastructure.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import com.practice.entity.Person;
import com.practice.repository.PersonRepository;

@Configuration
public class SpringBatchConfig {
	
	@Autowired
	private PersonRepository personRepository;

	@Bean
	public Job job(JobRepository jobRepository, Step step) {
		return new JobBuilder("importPersons", jobRepository)
				.start(step)
				.build();
	}
	
	@Bean
	public FlatFileItemReader<Person> reader(){
		return new FlatFileItemReaderBuilder<Person>()
				.name("personItemReader")
				.resource(new ClassPathResource("people-1000.csv"))
				.linesToSkip(1)
				.lineMapper(lineMapper())
				.targetType(Person.class)
				.build();
	}
	
	public LineMapper<Person> lineMapper(){
		DefaultLineMapper<Person> lineMapper = new DefaultLineMapper<>();
		
		DelimitedLineTokenizer lineTokenizer = new DelimitedLineTokenizer();
		lineTokenizer.setStrict(false);
		lineTokenizer.setDelimiter(",");
		lineTokenizer.setNames("id", "userId", "firstName", "lastName", "gender", "email", "phone", "dateOfBirth", "jobTitle");
		
		BeanWrapperFieldSetMapper<Person> fieldSetMapper = new BeanWrapperFieldSetMapper<>();
		fieldSetMapper.setTargetType(Person.class);
		
		lineMapper.setLineTokenizer(lineTokenizer);
		lineMapper.setFieldSetMapper(fieldSetMapper);
		return lineMapper;
	}
	
	@Bean
	public Step step(JobRepository jobRepository, PlatformTransactionManager manager) {
		return new StepBuilder("insert-job", jobRepository)
				.<Person, Person>chunk(10, manager)
				.reader(reader())
				.processor(person -> {
					person.setFirstName(person.getFirstName().toUpperCase());
					person.setLastName(person.getLastName().toUpperCase());
					return person;
					})
				.writer(writer())
				.build();
	}
	
	@Bean
	public RepositoryItemWriter<Person> writer(){
		RepositoryItemWriter<Person> writer = new RepositoryItemWriter<>(personRepository);
		writer.setMethodName("save");
		return writer;
	}
	
}
