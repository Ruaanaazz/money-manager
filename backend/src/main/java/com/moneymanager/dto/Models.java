package com.moneymanager.dto;

import com.moneymanager.entity.Kind;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class Models {
    private Models() {}

    public record Register(@NotBlank @Size(max=100) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=10,max=72) String password) {}
    public record Login(@NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(max=72) String password) {}
    public record Activate(@NotBlank @Pattern(regexp="[a-f0-9]{64}") String token, @NotBlank @Size(max=72) String password) {}
    public record ProfileUpdate(@NotBlank @Size(max=100) String name) {}
    public record Profile(long id, String name, String email, String avatar) {}
    public record Session(String token, Profile profile) {}
    public record Registration(String message, String activationUrl) {}
    public record CategoryInput(@NotBlank @Size(max=60) String name, @NotNull Kind kind) {}
    public record CategoryView(long id, String name, Kind kind) {}
    public record EntryInput(@NotBlank @Size(max=120) String title,
        @NotNull Kind kind, @NotNull @Positive Long categoryId,
        @NotNull @Digits(integer=13,fraction=2) @DecimalMin("0.01") BigDecimal amount,
        @NotNull LocalDate date, @Size(max=500) String note) {}
    public record EntryView(long id, String title, Kind kind, CategoryView category,
        BigDecimal amount, LocalDate date, String note) {}
    public record Filters(String search, Kind kind, Long categoryId, LocalDate from, LocalDate to) {}
    public record PageView(List<EntryView> items, int page, int pages, long total) {}
    public record Totals(BigDecimal income, BigDecimal expense, BigDecimal savingsRate) {}
    public record Trend(String month, BigDecimal income, BigDecimal expense) {}
    public record Breakdown(String name, BigDecimal amount) {}
    public record Dashboard(BigDecimal balance, Totals current, Totals previous, List<Trend> trend,
        List<Breakdown> breakdown, List<EntryView> recent) {}
}
