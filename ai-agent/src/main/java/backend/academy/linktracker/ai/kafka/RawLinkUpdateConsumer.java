package backend.academy.linktracker.ai.kafka;

import backend.academy.linktracker.ai.dto.ProcessedLinkUpdateDto;
import backend.academy.linktracker.ai.dto.RawLinkUpdateDto;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import backend.academy.linktracker.ai.service.UpdateProcessingService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class RawLinkUpdateConsumer {
    private final UpdateProcessingService processingService;
    private final KafkaTemplate<String, ProcessedLinkUpdateDto> kafkaTemplate;
    private final AiAgentProperties properties;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @KafkaListener(topics = "${ai-agent.kafka.raw-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void receive(String payload) {
        RawLinkUpdateDto update;
        try {
            update = objectMapper.readValue(payload, RawLinkUpdateDto.class);
        } catch (JacksonException e) {
            log.atError()
                    .setMessage("Invalid raw link update message")
                    .addKeyValue("topic", properties.getKafka().getRawTopic())
                    .setCause(e)
                    .log();
            return;
        }

        Set<ConstraintViolation<RawLinkUpdateDto>> violations = validator.validate(update);
        if (!violations.isEmpty()) {
            log.atError()
                    .setMessage("Invalid raw link update structure")
                    .addKeyValue("topic", properties.getKafka().getRawTopic())
                    .addKeyValue("violations", violations.size())
                    .log();
            return;
        }

        log.atInfo()
                .setMessage("Raw link update received")
                .addKeyValue("id", update.id())
                .addKeyValue("author", update.author())
                .log();

        processingService.process(update).ifPresentOrElse(this::sendProcessed, () -> log.atInfo()
                .setMessage("Raw link update filtered")
                .addKeyValue("id", update.id())
                .log());
    }

    private void sendProcessed(ProcessedLinkUpdateDto update) {
        kafkaTemplate.send(properties.getKafka().getProcessedTopic(), update.url(), update);
        log.atInfo()
                .setMessage("Processed link update sent")
                .addKeyValue("topic", properties.getKafka().getProcessedTopic())
                .addKeyValue("id", update.id())
                .log();
    }
}
