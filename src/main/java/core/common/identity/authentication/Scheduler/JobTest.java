package core.common.identity.authentication.Scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class JobTest {

    // Run test schedule
    @Scheduled(fixedRate = 500000)
    public void runJob() {
        System.out.println("Job chạy mỗi 5 giây!");
    }
}
