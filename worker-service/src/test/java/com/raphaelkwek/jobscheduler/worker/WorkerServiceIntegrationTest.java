package com.raphaelkwek.jobscheduler.worker;

import com.raphaelkwek.jobscheduler.common.kafka.JobTopics;
import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobEvent;
import com.raphaelkwek.jobscheduler.common.model.JobStatus;
import com.raphaelkwek.jobscheduler.worker.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Testcontainers
@SpringBootTest
class WorkerServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.7.0"));

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
        // worker-service's application.yml only configures a Kafka *consumer* (it has no
        // producer section, since in production it never publishes). This test needs to
        // publish a JobEvent itself (standing in for api-service), so it must supply its
        // own producer serializers here rather than relying on Spring Boot's default
        // StringSerializer, which would throw a ClassCastException when handed a JobEvent.
        registry.add("spring.kafka.producer.key-serializer",
                () -> "org.apache.kafka.common.serialization.StringSerializer");
        registry.add("spring.kafka.producer.value-serializer",
                () -> "org.springframework.kafka.support.serializer.JsonSerializer");
    }

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private KafkaTemplate<String, JobEvent> kafkaTemplate;

    @Test
    void workerProcessesJobAndMarksSucceeded(@TempDir Path tempDir) throws Exception {
        Path inputPath = tempDir.resolve("input.png");
        Path outputPath = tempDir.resolve("output.png");
        BufferedImage source = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(source, "png", new File(inputPath.toString()));

        String payload = "{\"inputPath\":\"" + inputPath + "\",\"outputPath\":\"" + outputPath
                + "\",\"width\":50,\"height\":50}";
        UUID jobId = UUID.randomUUID();
        Job job = new Job(jobId, "image-resize", payload);
        jobRepository.save(job);

        kafkaTemplate.send(JobTopics.PENDING, jobId.toString(), new JobEvent(jobId, "image-resize", payload));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Job updated = jobRepository.findById(jobId).orElseThrow();
            assertThat(updated.getStatus()).isEqualTo(JobStatus.SUCCEEDED);
        });

        assertThat(outputPath.toFile()).exists();
    }
}
