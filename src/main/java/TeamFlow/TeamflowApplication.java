package TeamFlow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TeamflowApplication {

	public static void main(String[] args) {
		SpringApplication.run(TeamflowApplication.class, args);
	}

}
