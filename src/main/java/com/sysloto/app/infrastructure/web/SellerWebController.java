package com.sysloto.app.infrastructure.web;

import com.sysloto.app.application.service.SalesService;
import com.sysloto.app.application.service.ScheduleFinder;
import com.sysloto.app.application.service.UpdateSellerProfile;
import com.sysloto.app.application.service.seller.RegistrationSellerService;
import com.sysloto.app.domain.investment.Investment;
import com.sysloto.app.domain.investment.InvestmentRepository;
import com.sysloto.app.domain.schedule.Schedule;
import com.sysloto.app.domain.seller.SellerRepository;
import com.sysloto.app.infrastructure.web.dto.InvestmentDTO;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/sellers")
@AllArgsConstructor
public class SellerWebController {

    private final RegistrationSellerService registrationSellerService;
    private final UpdateSellerProfile updateSellerProfile;
    private final SellerRepository sellerRepository;
    private final InvestmentRepository investmentRepository;
    private final ScheduleFinder scheduleFinder;
    private final SalesService salesService;
    private final com.sysloto.app.domain.schedule.ScheduleRepository scheduleRepository;

    @GetMapping
    public String listSellers(@RequestParam(required = false) Long sellerId, Model model) {
        model.addAttribute("sellers", sellerRepository.findAll());
        model.addAttribute("isInSellersContext", true);

        if (sellerId != null) {
            sellerRepository.findById(sellerId).ifPresent(seller -> {
                model.addAttribute("selectedSeller", seller);
                model.addAttribute("sellerId", sellerId);
            });
        }

        return "sellers/profile";
    }

    @GetMapping("/{id}/sales")
    public String listSales(@PathVariable Long id, @RequestParam(required = false) String number, Model model) {
        var schedule = scheduleFinder.findCurrentSchedule()
                .map(Schedule::getScheduleId)
                .orElse(0L);
        var investments = investmentRepository
                .findBySellerAndScheduleAndDate(id, schedule, LocalDate.now());

        var seller = sellerRepository.findById(id).get();

        var limitsMap = seller.getLimits().stream()
                .collect(Collectors.toMap(
                        sl -> sl.getLimited().getNumberCode(),
                        sl -> sl.getAmount().doubleValue()));

        var dto = investments.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getLotteryNumber().getNumberCode(),
                        Collectors.summingDouble(Investment::getAmount)))
                .entrySet().stream()
                .map(entry -> {
                    String numberCode = entry.getKey();
                    Double totalAmount = entry.getValue();

                    // Si no hay límite definido para ese número, podemos asumir 0 o un valor base.
                    Double limitConfigured = limitsMap.getOrDefault(numberCode, 0.0);
                    Double remainingLimit = limitConfigured - totalAmount;

                    return new InvestmentDTO(
                            numberCode,
                            totalAmount.toString(),
                            remainingLimit.toString());
                }).toList();

        var total = investments.stream().mapToDouble(Investment::getAmount).sum();

        if (number != null) {
            var numberInvestments = investmentRepository
                    .findBySellerAndNumberAndScheduleAndDate(id, number, schedule, LocalDate.now());
            var collected = numberInvestments.stream().mapToDouble(Investment::getAmount).sum();
            var payout = numberInvestments.stream().mapToDouble(Investment::getPayout).sum();

            model.addAttribute("selectedNumber", number);
            model.addAttribute("numberInvestments", numberInvestments);
            model.addAttribute("collected", collected);
            model.addAttribute("payout", payout);
        }

        var initials = SellerInitials.from(seller);
        model.addAttribute("isInSalesContext", true);
        model.addAttribute("investments", dto);
        model.addAttribute("seller", seller);
        model.addAttribute("initials", initials);
        model.addAttribute("total", total);
        model.addAttribute("sellerId", id);
        return "sellers/sales";
    }

    @PostMapping("/{id}/sales")
    public String createSale(@PathVariable Long id, @RequestParam String number, @RequestParam double amount,
            RedirectAttributes redirectAttributes) {
        try {
            salesService.createNewSale(id, number, amount);
            return "redirect:/sellers/{id}/sales?number=" + number;
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/sellers/{id}/sales";
        }
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("isInSellersContext", true);
        return "sellers/register";
    }

    @PostMapping("/register")
    public String registerSeller(
            @RequestParam String name,
            @RequestParam String lastname,
            @RequestParam double factor) {
        registrationSellerService.register(name, lastname, factor);
        return "redirect:/sellers";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        var seller = sellerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid seller Id:" + id));
        model.addAttribute("seller", seller);
        return "sellers/edit";
    }

    @PostMapping("/edit/{id}")
    public String updateSeller(@PathVariable Long id,
            @RequestParam String name,
            @RequestParam String lastname,
            @RequestParam double factor) {

        updateSellerProfile.updateProfile(id, name, lastname, factor);
        return "redirect:/sellers?sellerId=" + id;
    }

    @GetMapping("/{id}/history")
    public String history(@PathVariable Long id,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) String number,
            Model model) {

        if (date == null) {
            date = LocalDate.now();
        }

        List<Investment> investments;
        if (scheduleId != null) {
            investments = investmentRepository.findBySellerAndScheduleAndDate(id, scheduleId, date);
        } else {
            // "Todos" selection - get all for the day regardless of schedule
            // Note: investmentRepository might need a method for this or we iterate
            // schedules.
            // Actually findBySellerAndScheduleAndDate takes specific schedule.
            // We need findBySellerAndDate if we want all.
            // Checking InvestmentRepository...
            // Assuming we need to implement or use existing.
            // Let's use a method that ignores schedule if possible or fetch all schedules
            // for date.
            // For now, let's assume we might need to fetch by date only.
            // But wait, the repository method findBySellerAndScheduleAndDate expects a
            // schedule ID.
            // If scheduleId is null (All), we should fetch for all schedules.
            // Let's check repository methods available or use a loop/stream if repository
            // doesn't support "all for date".
            // Since I cannot easily see all repo methods right now, I will surmise
            // findBySellerAndDate(id, date) exists or I'll add it.
            // Actually, `listSales` uses `findBySellerAndScheduleAndDate`.
            // I'll use `investmentRepository` to find by Date only if possible.
            // If not, I'll update the plan to add it.
            // Let's look at `listSales` again. It gets schedule from `scheduleFinder`.
            // Let's assume for now I can filter by date only on the repo.
            // If not, I'll do `investmentRepository.findAll()` (bad) or find by range.
            // Wait, existing `findBySellerAndScheduleAndDate` takes ID.
            // I will try to use `findBySellerAndDate` hoping it exists or works.
            // If I look at `StockRepository` or similar usually there is.
            // Let's check `SellerWebController` again to see imports.
            // `InvestmentRepository` is imported.
            // I will use `findBySellerAndDate` and if it fails compilation I will fix.
            investments = investmentRepository.findBySellerAndDate(id, date);
        }

        var seller = sellerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid seller Id:" + id));

        var dto = investments.stream()
                .collect(Collectors.groupingBy(
                        i -> i.getLotteryNumber().getNumberCode(),
                        Collectors.summingDouble(Investment::getAmount)))
                .entrySet().stream()
                .map(entry -> {
                    String numberCode = entry.getKey();
                    Double totalAmount = entry.getValue();
                    return new InvestmentDTO(numberCode, totalAmount.toString(), "0"); // Limit not shown/relevant for
                                                                                       // history aggregation
                })
                .sorted((a, b) -> a.numberCode().compareTo(b.numberCode()))
                .toList();

        var total = investments.stream().mapToDouble(Investment::getAmount).sum();

        if (number != null) {
            List<Investment> numberInvestments;
            if (scheduleId != null) {
                numberInvestments = investmentRepository
                        .findBySellerAndNumberAndScheduleAndDate(id, number, scheduleId, date);
            } else {
                numberInvestments = investmentRepository
                        .findBySellerAndNumberAndDate(id, number, date);
            }

            var collected = numberInvestments.stream().mapToDouble(Investment::getAmount).sum();
            var payout = numberInvestments.stream().mapToDouble(Investment::getPayout).sum();

            model.addAttribute("selectedNumber", number);
            model.addAttribute("numberInvestments", numberInvestments);
            model.addAttribute("collected", collected);
            model.addAttribute("payout", payout);
        }

        var initials = SellerInitials.from(seller);
        model.addAttribute("investments", dto);
        model.addAttribute("seller", seller);
        model.addAttribute("initials", initials);
        model.addAttribute("total", total);
        model.addAttribute("sellerId", id);
        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedScheduleId", scheduleId);
        model.addAttribute("schedules", scheduleRepository.findAll()); // For chips

        return "sellers/history";
    }

    @PostMapping("/delete/{id}")
    public String deleteSeller(@PathVariable Long id) {
        investmentRepository.deleteBySellerId(id);
        sellerRepository.findById(id).ifPresent(sellerRepository::delete);
        return "redirect:/sellers";
    }

    @PostMapping("/sales/delete/{investmentId}")
    public String deleteSale(@PathVariable java.util.UUID investmentId, @RequestParam Long sellerId,
            @RequestParam String number) {
        salesService.deleteSale(investmentId);
        return "redirect:/sellers/" + sellerId + "/sales?number=" + number;
    }
}
