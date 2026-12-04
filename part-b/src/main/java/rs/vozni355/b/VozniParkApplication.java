package rs.vozni355.b;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import rs.vozni355.b.config.AppProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class VozniParkApplication {

    public static void main(String[] args) {
        SpringApplication.run(VozniParkApplication.class, args);
    }
}
