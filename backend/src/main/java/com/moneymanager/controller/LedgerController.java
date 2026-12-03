package com.moneymanager.controller;

import static com.moneymanager.dto.Models.*;
import static com.moneymanager.controller.AccountsController.owner;
import com.moneymanager.service.*;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class LedgerController {
    private final Ledger ledger;
    private final Identity identity;
    private final Spreadsheet spreadsheet;
    private final MailDelivery mail;

    public LedgerController(Ledger ledger, Identity identity, Spreadsheet spreadsheet, MailDelivery mail) {
        this.ledger = ledger;
        this.identity = identity;
        this.spreadsheet = spreadsheet;
        this.mail = mail;
    }

    @GetMapping("/categories")
    List<CategoryView> categories(@AuthenticationPrincipal Jwt jwt) { return ledger.categories(owner(jwt)); }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    CategoryView createCategory(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CategoryInput input) {
        return ledger.saveCategory(owner(jwt), null, input);
    }

    @PutMapping("/categories/{id}")
    CategoryView editCategory(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody CategoryInput input) {
        return ledger.saveCategory(owner(jwt), id, input);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeCategory(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) { ledger.deleteCategory(owner(jwt), id); }

    @GetMapping({"/transactions", "/filter"})
    PageView entries(@AuthenticationPrincipal Jwt jwt, @ModelAttribute Filters filters,
        @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
        @RequestParam(defaultValue="date") String sort, @RequestParam(defaultValue="desc") String direction) {
        return ledger.list(owner(jwt), filters, page, size, sort, direction);
    }

    @GetMapping("/transactions/{id}")
    EntryView getEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) { return ledger.get(owner(jwt), id); }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    EntryView createEntry(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EntryInput input) {
        return ledger.saveEntry(owner(jwt), null, input);
    }

    @PutMapping("/transactions/{id}")
    EntryView editEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody EntryInput input) {
        return ledger.saveEntry(owner(jwt), id, input);
    }

    @DeleteMapping("/transactions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) { ledger.deleteEntry(owner(jwt), id); }

    @GetMapping("/dashboard")
    Dashboard dashboard(@AuthenticationPrincipal Jwt jwt, @RequestParam(required=false) YearMonth month) {
        return ledger.dashboard(owner(jwt), month == null ? YearMonth.now() : month);
    }

    @GetMapping("/notifications")
    List<String> notifications(@AuthenticationPrincipal Jwt jwt) { return ledger.notifications(owner(jwt)); }

    @GetMapping("/transactions/export")
    ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt, @ModelAttribute Filters filters) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=transactions.xlsx")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(spreadsheet.write(ledger.export(owner(jwt), filters)));
    }

    @PostMapping("/transactions/export/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void email(@AuthenticationPrincipal Jwt jwt, @ModelAttribute Filters filters) {
        long account = owner(jwt);
        mail.send(identity.profile(account).email(), "Your Money Manager export",
            "Your requested transaction export is attached.", spreadsheet.write(ledger.export(account, filters)));
    }
}
