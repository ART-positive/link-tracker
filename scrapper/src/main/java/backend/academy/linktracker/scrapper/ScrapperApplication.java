package backend.academy.linktracker.scrapper;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableConfigurationProperties({GithubProperties.class, StackoverflowProperties.class})
@EnableScheduling
@Slf4j
public class ScrapperApplication {

    static void main(String[] args) {

        SpringApplication app = new SpringApplication(ScrapperApplication.class);

        app.addListeners(event -> {
            if (event instanceof ApplicationReadyEvent) {
                var context = ((ApplicationReadyEvent) event).getApplicationContext();
                var githubProps = context.getBean(GithubProperties.class);
                var soProps = context.getBean(StackoverflowProperties.class);

                log.atInfo()
                        .setMessage("Configuration loaded")
                        .addKeyValue(
                                "github.token.length",
                                githubProps.getToken() != null
                                        ? githubProps.getToken().length()
                                        : 0)
                        .addKeyValue(
                                "github.token.starts_with",
                                githubProps.getToken() != null
                                        ? githubProps
                                                .getToken()
                                                .substring(
                                                        0,
                                                        Math.min(
                                                                4,
                                                                githubProps
                                                                        .getToken()
                                                                        .length()))
                                        : "null")
                        .addKeyValue(
                                "stackoverflow.key.length",
                                soProps.getKey() != null ? soProps.getKey().length() : 0)
                        .log();
            }
        });

        app.run(args);
    }
}
