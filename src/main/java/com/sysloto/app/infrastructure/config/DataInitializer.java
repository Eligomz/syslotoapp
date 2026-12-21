package com.sysloto.app.infrastructure.config;

import com.sysloto.app.domain.investment.LotteryNumberRepository;
import com.sysloto.app.domain.investment.LotteryNumber;
import com.sysloto.app.domain.schedule.SaleSpecification;
import com.sysloto.app.domain.schedule.Schedule;
import com.sysloto.app.domain.schedule.ScheduleRepository;
import lombok.AllArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.time.LocalTime;

@Configuration
@AllArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final ScheduleRepository scheduleRepository;
    private final LotteryNumberRepository lotteryNumberRepository;

    @Override
    public void run(String @NonNull ... args) {
        if (scheduleRepository.count() == 0) {
            // Mañana: 08:00 - 11:30
            scheduleRepository.save(Schedule.create("Mañana",
                    new SaleSpecification(LocalTime.of(8, 0), LocalTime.of(12, 5))));

            // Tarde: 16:00 - 23:59
            scheduleRepository.save(Schedule.create("Tarde",
                    new SaleSpecification(LocalTime.of(13, 0), LocalTime.of(15, 5))));

            // Extra: 16:00 - 23:59
            scheduleRepository.save(Schedule.create("Extra",
                    new SaleSpecification(LocalTime.of(16, 0), LocalTime.of(18, 5))));

            // Noche: 00:00 - 08:00
            scheduleRepository.save(Schedule.create("Noche",
                    new SaleSpecification(LocalTime.of(19, 0), LocalTime.of(21, 5))));
        }

        // Esta comprobación protege tus datos de reinicios
        if (lotteryNumberRepository.count() == 0) {
            for (int i = 0; i <= 99; i++) {
                String formattedNumber = String.format("%02d", i);
                lotteryNumberRepository.save(LotteryNumber.of(formattedNumber));
            }
        }
    }
}
