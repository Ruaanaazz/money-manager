package com.moneymanager.repository;
import com.moneymanager.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface Accounts extends JpaRepository<Account, Long> {
    Optional<Account> findByEmail(String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findForUpdateByEmail(String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findByActivationHash(String hash);
}
