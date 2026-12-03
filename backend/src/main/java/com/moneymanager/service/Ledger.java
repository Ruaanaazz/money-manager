package com.moneymanager.service;

import static com.moneymanager.dto.Models.*;
import static com.moneymanager.entity.Kind.*;
import com.moneymanager.entity.*;
import com.moneymanager.repository.*;
import jakarta.persistence.criteria.Predicate;
import java.math.*;
import java.time.*;
import java.util.*;
import org.hibernate.Hibernate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class Ledger {
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "bookedOn", "id");
    private final Categories categories;
    private final Entries entries;

    public Ledger(Categories categories, Entries entries) {
        this.categories = categories;
        this.entries = entries;
    }

    public List<CategoryView> categories(long owner) {
        return categories.findByOwnerIdOrderByNameAsc(owner).stream().map(this::view).toList();
    }

    @Transactional
    public CategoryView saveCategory(long owner, Long id, CategoryInput input) {
        Category category = id == null ? new Category() : category(owner, id);
        if (id != null && category.kind != input.kind() && entries.existsByCategoryIdAndOwnerId(id, owner)) {
            throw error(HttpStatus.CONFLICT, "Move this category’s transactions before changing its type.");
        }
        category.ownerId = owner;
        category.name = input.name().strip();
        category.normalizedName = category.name.toLowerCase(Locale.ROOT);
        category.kind = input.kind();
        return view(categories.saveAndFlush(category));
    }

    @Transactional
    public void deleteCategory(long owner, long id) {
        Category category = category(owner, id);
        if (entries.existsByCategoryIdAndOwnerId(id, owner)) {
            throw error(HttpStatus.CONFLICT, "Move or delete this category’s transactions first.");
        }
        categories.delete(category);
        categories.flush();
    }

    public PageView list(long owner, Filters filters, int page, int size, String sort, String direction) {
        if (page < 0 || size < 1 || size > 100) throw error(HttpStatus.BAD_REQUEST, "Invalid page or page size.");
        String property = switch (sort) {
            case "date" -> "bookedOn";
            case "title" -> "title";
            case "amount" -> "amount";
            default -> throw error(HttpStatus.BAD_REQUEST, "Sort by date, title, or amount.");
        };
        Sort.Direction order = Sort.Direction.fromOptionalString(direction)
            .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "Direction must be asc or desc."));
        Page<Entry> results = entries.findAll(spec(owner, filters), PageRequest.of(page, size, Sort.by(order, property, "id")));
        return new PageView(results.stream().map(this::view).toList(), page, results.getTotalPages(), results.getTotalElements());
    }

    public EntryView get(long owner, long id) { return view(entry(owner, id)); }

    @Transactional
    public EntryView saveEntry(long owner, Long id, EntryInput input) {
        Entry entry = id == null ? new Entry() : entry(owner, id);
        Category category = category(owner, input.categoryId());
        if (category.kind != input.kind()) {
            throw error(HttpStatus.BAD_REQUEST, "Choose an " + (input.kind() == INCOME ? "income" : "expense")
                + " category for this transaction.");
        }
        entry.ownerId = owner;
        entry.category = category;
        entry.kind = input.kind();
        entry.title = input.title().strip();
        entry.amount = input.amount();
        entry.bookedOn = input.date();
        entry.note = input.note() == null ? "" : input.note().strip();
        return view(entries.saveAndFlush(entry));
    }

    @Transactional
    public void deleteEntry(long owner, long id) { entries.delete(entry(owner, id)); }

    public List<EntryView> export(long owner, Filters filters) {
        Page<Entry> page = entries.findAll(spec(owner, filters), PageRequest.of(0, 10000, NEWEST));
        if (page.getTotalElements() > 10000) throw error(HttpStatus.BAD_REQUEST, "Narrow the filters to 10,000 rows or fewer.");
        return page.stream().map(this::view).toList();
    }

    public Dashboard dashboard(long owner, YearMonth month) {
        YearMonth first = month.minusMonths(5);
        Map<YearMonth, Map<Kind, BigDecimal>> monthly = new HashMap<>();
        for (Entries.MonthlyTotal row : entries.monthly(owner, first.atDay(1), month.atEndOfMonth())) {
            YearMonth booked = YearMonth.of(row.getBookedYear(), row.getBookedMonth());
            monthly.computeIfAbsent(booked, ignored -> new EnumMap<>(Kind.class)).put(row.getKind(), row.getTotal());
        }
        List<Trend> trend = new ArrayList<>();
        for (YearMonth point = first; !point.isAfter(month); point = point.plusMonths(1)) {
            Totals totals = totals(monthly.getOrDefault(point, Map.of()));
            trend.add(new Trend(point.toString(), totals.income(), totals.expense()));
        }
        List<Breakdown> breakdown = entries.breakdown(owner, EXPENSE, month.atDay(1), month.atEndOfMonth())
            .stream().map(row -> new Breakdown(row.getName(), row.getTotal())).toList();
        BigDecimal balance = entries.sums(owner).stream()
            .map(row -> row.getKind() == INCOME ? row.getTotal() : row.getTotal().negate())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<EntryView> recent = entries.findAll(spec(owner, new Filters(null, null, null, null, null)), PageRequest.of(0, 5, NEWEST))
            .stream().map(this::view).toList();
        return new Dashboard(balance, totals(monthly.getOrDefault(month, Map.of())),
            totals(monthly.getOrDefault(month.minusMonths(1), Map.of())), trend, breakdown, recent);
    }

    public List<String> notifications(long owner) {
        if (categories(owner).isEmpty()) return List.of("Create your first category to start organizing transactions.");
        if (entries.sums(owner).isEmpty()) return List.of("Add an income or expense to start tracking your cash flow.");
        return List.of();
    }

    private Totals totals(Map<Kind, BigDecimal> items) {
        BigDecimal income = items.getOrDefault(INCOME, BigDecimal.ZERO);
        BigDecimal expense = items.getOrDefault(EXPENSE, BigDecimal.ZERO);
        BigDecimal rate = income.signum() == 0 ? null :
            income.subtract(expense).multiply(BigDecimal.valueOf(100)).divide(income, 1, RoundingMode.HALF_UP);
        return new Totals(income, expense, rate);
    }

    private Specification<Entry> spec(long owner, Filters filters) {
        if (filters.from() != null && filters.to() != null && filters.from().isAfter(filters.to())) {
            throw error(HttpStatus.BAD_REQUEST, "Start date must be on or before end date.");
        }
        if (filters.search() != null && filters.search().length() > 120) {
            throw error(HttpStatus.BAD_REQUEST, "Search is limited to 120 characters.");
        }
        return (root, query, cb) -> {
            if (query != null && query.getResultType() == Entry.class) root.fetch("category");
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(cb.equal(root.get("ownerId"), owner));
            if (filters.kind() != null) conditions.add(cb.equal(root.get("kind"), filters.kind()));
            if (filters.categoryId() != null) conditions.add(cb.equal(root.get("category").get("id"), filters.categoryId()));
            if (filters.from() != null) conditions.add(cb.greaterThanOrEqualTo(root.get("bookedOn"), filters.from()));
            if (filters.to() != null) conditions.add(cb.lessThanOrEqualTo(root.get("bookedOn"), filters.to()));
            if (filters.search() != null && !filters.search().isBlank()) {
                String escaped = filters.search().strip().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
                String term = "%" + escaped + "%";
                conditions.add(cb.or(cb.like(cb.lower(root.get("title")), term, '!'),
                    cb.like(cb.lower(root.get("note")), term, '!')));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }

    private Entry entry(long owner, long id) {
        return entries.findByIdAndOwnerId(id, owner).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Transaction not found."));
    }

    private Category category(long owner, long id) {
        Category category = categories.findByIdAndOwnerId(id, owner)
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Category not found."));
        return (Category) Hibernate.unproxy(category);
    }

    private CategoryView view(Category category) { return new CategoryView(category.id, category.name, category.kind); }

    private EntryView view(Entry entry) {
        Category loaded = (Category) Hibernate.unproxy(entry.category);
        return new EntryView(entry.id, entry.title, entry.kind, view(loaded), entry.amount, entry.bookedOn, entry.note);
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
